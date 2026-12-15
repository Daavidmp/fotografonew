import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { mountComposable } from "~/test-setup";
import { usePaymentCountdown } from "./usePaymentCountdown";

const CREATED = "2026-12-15T10:00:00Z";

describe("usePaymentCountdown", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();
    vi.setSystemTime(new Date("2026-12-15T10:01:00Z"));
  });

  afterEach(() => vi.useRealTimers());

  it("should start at what is left of the 15 minutes and tick down every second", () => {
    const { result, unmount } = mountComposable(() => usePaymentCountdown(() => CREATED));
    expect(result.label.value).toBe("14:00");

    vi.advanceTimersByTime(5000);

    expect(result.label.value).toBe("13:55");
    unmount();
  });

  it("should flag expiry at zero and stop ticking", () => {
    vi.setSystemTime(new Date("2026-12-15T10:14:58Z"));
    const { result, unmount } = mountComposable(() => usePaymentCountdown(() => CREATED));

    vi.advanceTimersByTime(3000);

    expect(result.isExpired.value).toBe(true);
    expect(vi.getTimerCount()).toBe(0);
    unmount();
  });
});
