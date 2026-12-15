// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/plans.service";
import { usePlansStore } from "./plans.store";

vi.mock("../services/plans.service");
vi.mock("~/shared/services/auth.service");

describe("plans store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should keep the catalogue and my plan", async () => {
    vi.mocked(service.fetchPlans).mockResolvedValue([{ code: "FREE" } as service.PlanDto]);
    vi.mocked(service.fetchMySubscription).mockResolvedValue({
      planCode: "FREE",
    } as service.SubscriptionDto);
    const store = usePlansStore();

    await store.loadPlans();
    await store.loadMine();

    expect(store.plans).toHaveLength(1);
    expect(store.mine?.planCode).toBe("FREE");
  });

  it("should replace my plan with what starting and cancelling answer", async () => {
    vi.mocked(service.startSubscription).mockResolvedValue({
      planCode: "PREMIUM",
      cancelAtPeriodEnd: false,
    } as service.SubscriptionDto);
    vi.mocked(service.cancelSubscription).mockResolvedValue({
      planCode: "PREMIUM",
      cancelAtPeriodEnd: true,
    } as service.SubscriptionDto);
    const store = usePlansStore();

    await store.start("PREMIUM", "YEAR");
    expect(service.startSubscription).toHaveBeenCalledWith({
      planCode: "PREMIUM",
      interval: "YEAR",
    });
    expect(store.mine?.cancelAtPeriodEnd).toBe(false);

    await store.cancel();
    expect(store.mine?.cancelAtPeriodEnd).toBe(true);
  });
});
