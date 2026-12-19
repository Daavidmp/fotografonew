import { errorStatus } from "~/shared/transformers/apiError.transformer";
import type { BillingInterval, PlanDto, SubscriptionDto } from "../services/plans.service";

/** The slice of vue-i18n the plan prices need on top of the kernel's: a named number format. */
export type PlansI18n = I18nLike & { n: (value: number, format: string) => string };

export const FREE_PLAN_CODE = "FREE";
const HTTP_PAYMENT_REQUIRED = 402;
const HTTP_CONFLICT = 409;
const CENTS = 100;

export interface PlanView {
  code: string;
  name: string;
  monthlyPriceLabel: string;
  yearlyPriceLabel: string;
  quotaLabel: string;
  trialLabel: string;
  features: string[];
  /** Only paid plans with a trial can be tried; the FREE plan is what everyone already has. */
  canTry: boolean;
}

export interface SubscriptionView {
  planName: string;
  isFree: boolean;
  statusLabel: string;
  quotaLabel: string;
  /** "Active until <date>" / "Trial ends on <date>", empty for the free plan. */
  periodLabel: string;
  isCancelling: boolean;
  canCancel: boolean;
  /** Whether the person already has Premium, live or in trial: no second one can be started. */
  hasLiveSubscription: boolean;
}

/** A plan without a price (`null` or 0) is the free one. */
function priceLabel(cents: number | null, perKey: string, i18n: PlansI18n): string {
  return cents === null || cents === 0
    ? i18n.t("plans.free")
    : i18n.t(perKey, { price: i18n.n(cents / CENTS, "currency") });
}

function quotaLabel(quota: number | null, i18n: I18nLike): string {
  return quota === null
    ? i18n.t("plans.unlimited")
    : i18n.t("plans.quota", { count: quota }, quota);
}

export function toPlanView(dto: PlanDto, i18n: PlansI18n): PlanView {
  const features: string[] = [];
  features.push(i18n.t(dto.adFree ? "plans.features.adFree" : "plans.features.withAds"));
  if (dto.allLessons) features.push(i18n.t("plans.features.allLessons"));
  return {
    code: dto.code,
    name: dto.name,
    monthlyPriceLabel: priceLabel(dto.monthlyPriceCents, "plans.perMonth", i18n),
    yearlyPriceLabel: priceLabel(dto.yearlyPriceCents, "plans.perYear", i18n),
    quotaLabel: quotaLabel(dto.dailyCorrectionQuota, i18n),
    trialLabel: dto.trialDays > 0 ? i18n.t("plans.trial", { days: dto.trialDays }) : "",
    features,
    canTry: dto.code !== FREE_PLAN_CODE && dto.trialDays > 0,
  };
}

export function toSubscriptionView(dto: SubscriptionDto, i18n: I18nLike): SubscriptionView {
  const isFree = dto.id === null;
  const date = (value: string) => (i18n.d ? i18n.d(value, "long") : value);
  let periodLabel = "";
  if (dto.status === "TRIALING" && dto.trialEndsAt)
    periodLabel = i18n.t("plans.current.trialEnds", { date: date(dto.trialEndsAt) });
  else if (dto.currentPeriodEnd)
    periodLabel = i18n.t("plans.current.periodEnd", { date: date(dto.currentPeriodEnd) });
  const live = dto.status === "TRIALING" || dto.status === "ACTIVE" || dto.status === "PAST_DUE";
  return {
    planName: isFree ? i18n.t("plans.current.free") : dto.planName,
    isFree,
    statusLabel: dto.status ? i18n.t(`plans.status.${dto.status}`) : "",
    quotaLabel: quotaLabel(dto.dailyCorrectionQuota, i18n),
    periodLabel,
    isCancelling: dto.cancelAtPeriodEnd,
    canCancel: !isFree && live && !dto.cancelAtPeriodEnd,
    hasLiveSubscription: !isFree && live,
  };
}

export interface InlineMessage {
  /** `info` is an expected situation (no payment yet, already subscribed), not a failure. */
  tone: "info" | "error";
  text: string;
}

/** Why starting the trial did not work: 402 and 409 are explained, anything else is a generic failure. */
export function startErrorMessage(error: unknown, i18n: I18nLike): InlineMessage {
  const status = errorStatus(error);
  if (status === HTTP_PAYMENT_REQUIRED)
    return { tone: "info", text: i18n.t("plans.messages.paymentUnavailable") };
  if (status === HTTP_CONFLICT)
    return { tone: "info", text: i18n.t("plans.messages.alreadySubscribed") };
  return { tone: "error", text: i18n.t("plans.messages.failed") };
}

export const BILLING_INTERVALS: BillingInterval[] = ["MONTH", "YEAR"];
