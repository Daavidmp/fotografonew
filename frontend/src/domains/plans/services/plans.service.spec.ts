// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  cancelSubscription,
  fetchMySubscription,
  fetchPlans,
  PLANS_URLS,
  startSubscription,
} from "./plans.service";

vi.mock("~/shared/services/httpClient", () => ({ apiService: { get: vi.fn(), post: vi.fn() } }));

describe("plans.service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: "body" } as never);
    vi.mocked(apiService.post).mockResolvedValue({ data: "body" } as never);
  });

  it("should read the catalogue and my plan from their endpoints", async () => {
    await fetchPlans();
    await fetchMySubscription();

    expect(apiService.get).toHaveBeenNthCalledWith(1, PLANS_URLS.plans, { signal: undefined });
    expect(apiService.get).toHaveBeenNthCalledWith(2, PLANS_URLS.mine, { signal: undefined });
  });

  it("should start a subscription without the error toast, because 402 and 409 are explained inline", async () => {
    await startSubscription({ planCode: "PREMIUM", interval: "MONTH" });

    expect(apiService.post).toHaveBeenCalledWith(
      PLANS_URLS.subscriptions,
      { planCode: "PREMIUM", interval: "MONTH" },
      { skipFeedbackInterceptor: true },
    );
  });

  it("should cancel through its own endpoint", async () => {
    expect(await cancelSubscription()).toBe("body");
    expect(apiService.post).toHaveBeenCalledWith(PLANS_URLS.cancel);
  });
});
