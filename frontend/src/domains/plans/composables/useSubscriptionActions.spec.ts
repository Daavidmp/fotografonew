import { beforeEach, describe, expect, it, vi } from "vitest";
import { mountComposable } from "~/test-setup";
import * as service from "../services/plans.service";
import { useSubscriptionActions } from "./useSubscriptionActions";

vi.mock("../services/plans.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/auth.service");

describe("useSubscriptionActions", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(console, "error").mockImplementation(() => undefined);
  });

  it("should confirm the trial started with the chosen interval", async () => {
    vi.mocked(service.startSubscription).mockResolvedValue({} as service.SubscriptionDto);
    const { result } = mountComposable(() => useSubscriptionActions());
    result.interval.value = "YEAR";

    await result.startTrial("PREMIUM");

    expect(service.startSubscription).toHaveBeenCalledWith({
      planCode: "PREMIUM",
      interval: "YEAR",
    });
    expect(result.message.value).toEqual({ tone: "info", text: "Tu prueba ha empezado." });
  });

  it("should explain a 402 inline as information, not as a failure", async () => {
    vi.mocked(service.startSubscription).mockRejectedValue({ response: { status: 402 } });
    const { result } = mountComposable(() => useSubscriptionActions());

    await result.startTrial("PREMIUM");

    expect(result.message.value?.tone).toBe("info");
    expect(result.message.value?.text).toContain("pago todavía no está disponible");
  });

  it("should confirm the cancellation", async () => {
    vi.mocked(service.cancelSubscription).mockResolvedValue({} as service.SubscriptionDto);
    const { result } = mountComposable(() => useSubscriptionActions());

    await result.cancel();

    expect(result.message.value?.text).toBe("Listo: tu suscripción no se renovará.");
  });
});
