import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const PLANS_URLS = {
  plans: "/api/plans",
  subscriptions: "/api/subscriptions",
  mine: "/api/subscriptions/me",
  cancel: "/api/subscriptions/me/cancel",
} as const;

export type BillingInterval = "MONTH" | "YEAR";
export type SubscriptionStatus = "TRIALING" | "ACTIVE" | "PAST_DUE" | "CANCELLED" | "EXPIRED";

export interface PlanDto {
  code: string;
  name: string;
  /** `null` (or 0) on the free plan. */
  monthlyPriceCents: number | null;
  yearlyPriceCents: number | null;
  currency: string;
  /** Corrections a day; `null` means unlimited. */
  dailyCorrectionQuota: number | null;
  adFree: boolean;
  allLessons: boolean;
  trialDays: number;
}

/** With no live subscription the backend answers the FREE plan with `id`, `status`, `interval` and dates at `null`. */
export interface SubscriptionDto {
  id: string | null;
  planCode: string;
  planName: string;
  status: SubscriptionStatus | null;
  interval: BillingInterval | null;
  trialEndsAt: string | null;
  currentPeriodStart: string | null;
  currentPeriodEnd: string | null;
  cancelAtPeriodEnd: boolean;
  premium: boolean;
  dailyCorrectionQuota: number | null;
  adFree: boolean;
}

export interface StartSubscriptionBody {
  planCode: string;
  interval: BillingInterval;
}

export async function fetchPlans(signal?: AbortSignal): Promise<PlanDto[]> {
  return (await apiService.get<PlanDto[]>(PLANS_URLS.plans, { signal })).data;
}

export async function fetchMySubscription(signal?: AbortSignal): Promise<SubscriptionDto> {
  return (await apiService.get<SubscriptionDto>(PLANS_URLS.mine, { signal })).data;
}

/** 402 (payment not available yet) and 409 (already subscribed) are explained inline, so the interceptor does not toast. */
export async function startSubscription(body: StartSubscriptionBody): Promise<SubscriptionDto> {
  return (
    await apiService.post<SubscriptionDto>(PLANS_URLS.subscriptions, body, {
      skipFeedbackInterceptor: true,
    })
  ).data;
}

export async function cancelSubscription(): Promise<SubscriptionDto> {
  return (await apiService.post<SubscriptionDto>(PLANS_URLS.cancel)).data;
}
