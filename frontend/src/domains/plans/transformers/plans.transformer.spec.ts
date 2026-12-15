// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { PlanDto, SubscriptionDto } from "../services/plans.service";
import { startErrorMessage, toPlanView, toSubscriptionView } from "./plans.transformer";

const i18n = {
  t: (key: string, named?: Record<string, unknown>) =>
    named ? `${key}:${JSON.stringify(named)}` : key,
  te: () => true,
  d: (value: Date | number | string, format?: string) => `${format}(${String(value)})`,
  n: (value: number, format: string) => `${format}(${value})`,
};

const plan = (over: Partial<PlanDto> = {}): PlanDto => ({
  code: "PREMIUM",
  name: "Premium",
  monthlyPriceCents: 999,
  yearlyPriceCents: null,
  currency: "EUR",
  monthlyCorrectionQuota: null,
  adFree: true,
  allLessons: true,
  trialDays: 7,
  ...over,
});

const subscription = (over: Partial<SubscriptionDto> = {}): SubscriptionDto => ({
  id: "s1",
  planCode: "PREMIUM",
  planName: "Premium",
  status: "TRIALING",
  interval: "MONTH",
  trialEndsAt: "2026-12-22T00:00:00Z",
  currentPeriodStart: "2026-12-15T00:00:00Z",
  currentPeriodEnd: "2027-01-15T00:00:00Z",
  cancelAtPeriodEnd: false,
  premium: true,
  monthlyCorrectionQuota: null,
  adFree: true,
  ...over,
});

describe("plans.transformer", () => {
  it("should format a price only when there is one and say it is undefined otherwise", () => {
    const view = toPlanView(plan(), i18n);

    expect(view.monthlyPriceLabel).toBe('plans.perMonth:{"price":"currency(9.99)"}');
    expect(view.yearlyPriceLabel).toBe("plans.priceTbd");
  });

  it("should call a null quota unlimited and a number a monthly allowance", () => {
    expect(toPlanView(plan(), i18n).quotaLabel).toBe("plans.unlimited");
    expect(toPlanView(plan({ monthlyCorrectionQuota: 1 }), i18n).quotaLabel).toBe(
      'plans.quota:{"count":1}',
    );
  });

  it("should let only a paid plan with a trial be tried", () => {
    expect(toPlanView(plan(), i18n).canTry).toBe(true);
    expect(toPlanView(plan({ code: "FREE", trialDays: 0 }), i18n).canTry).toBe(false);
  });

  it("should treat a subscription without id as the effective free plan with nothing to cancel", () => {
    const view = toSubscriptionView(
      subscription({
        id: null,
        planCode: "FREE",
        status: null,
        trialEndsAt: null,
        currentPeriodEnd: null,
        premium: false,
      }),
      i18n,
    );

    expect(view).toMatchObject({
      isFree: true,
      planName: "plans.current.free",
      statusLabel: "",
      periodLabel: "",
      canCancel: false,
      hasLiveSubscription: false,
    });
  });

  it("should show the trial end while trialing and allow cancelling once", () => {
    const view = toSubscriptionView(subscription(), i18n);

    expect(view.periodLabel).toContain("long(2026-12-22");
    expect(view.canCancel).toBe(true);
    expect(toSubscriptionView(subscription({ cancelAtPeriodEnd: true }), i18n)).toMatchObject({
      canCancel: false,
      isCancelling: true,
    });
  });

  it.each([
    [402, "info", "plans.messages.paymentUnavailable"],
    [409, "info", "plans.messages.alreadySubscribed"],
    [500, "error", "plans.messages.failed"],
  ])("should explain a %s when starting the trial", (status, tone, text) => {
    expect(startErrorMessage({ response: { status } }, i18n)).toEqual({ tone, text });
  });
});
