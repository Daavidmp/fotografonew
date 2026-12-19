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
  dailyCorrectionQuota: null,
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
  dailyCorrectionQuota: null,
  adFree: true,
  ...over,
});

describe("plans.transformer", () => {
  it("should format the price of a paid plan and call a plan without one free", () => {
    const view = toPlanView(plan({ monthlyPriceCents: 1999, yearlyPriceCents: 21000 }), i18n);

    expect(view.monthlyPriceLabel).toBe('plans.perMonth:{"price":"currency(19.99)"}');
    expect(view.yearlyPriceLabel).toBe('plans.perYear:{"price":"currency(210)"}');
    expect(toPlanView(plan({ monthlyPriceCents: null }), i18n).monthlyPriceLabel).toBe(
      "plans.free",
    );
    expect(toPlanView(plan({ monthlyPriceCents: 0 }), i18n).monthlyPriceLabel).toBe("plans.free");
  });

  it("should say whether the plan has ads", () => {
    expect(toPlanView(plan(), i18n).features).toContain("plans.features.adFree");
    expect(toPlanView(plan({ adFree: false }), i18n).features).toContain("plans.features.withAds");
  });

  it("should call a null quota unlimited and a number a daily allowance", () => {
    expect(toPlanView(plan(), i18n).quotaLabel).toBe("plans.unlimited");
    expect(toPlanView(plan({ dailyCorrectionQuota: 1 }), i18n).quotaLabel).toBe(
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
