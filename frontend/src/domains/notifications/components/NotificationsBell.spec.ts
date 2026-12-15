import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { enableAutoUnmount, flushPromises, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import * as service from "../services/notifications.service";
import NotificationsBell from "./NotificationsBell.vue";

vi.mock("../services/notifications.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/auth.service");

// A bell left mounted keeps listening on `document` and would answer the next test's visibility event.
enableAutoUnmount(afterEach);

async function mountBell(count: number) {
  vi.mocked(service.fetchUnreadCount).mockResolvedValue(count);
  const wrapper = mount(NotificationsBell, { global: { plugins: [createPinia()] } });
  await flushPromises();
  return wrapper;
}

describe("NotificationsBell", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();
  });
  afterEach(() => vi.useRealTimers());

  it("should link to the inbox with no counter when everything is read", async () => {
    const wrapper = await mountBell(0);

    expect(wrapper.find('[data-testid="notifications--bell-btn"]').attributes("href")).toBe(
      "/notifications",
    );
    expect(wrapper.find('[data-testid="notifications--bell-count-txt"]').exists()).toBe(false);
  });

  it.each([
    [3, "3"],
    [12, "9+"],
  ])("should show %i unread as '%s'", async (count, label) => {
    const wrapper = await mountBell(count);

    expect(wrapper.find('[data-testid="notifications--bell-count-txt"]').text()).toBe(label);
  });

  it("should refresh every minute while the tab is visible and stop once unmounted", async () => {
    const wrapper = await mountBell(1);
    vi.mocked(service.fetchUnreadCount).mockClear();

    await vi.advanceTimersByTimeAsync(60_000);
    expect(service.fetchUnreadCount).toHaveBeenCalledOnce();

    wrapper.unmount();
    await vi.advanceTimersByTimeAsync(120_000);
    expect(service.fetchUnreadCount).toHaveBeenCalledOnce();
  });

  it("should refresh when the person comes back to the tab", async () => {
    await mountBell(1);
    vi.mocked(service.fetchUnreadCount).mockClear();

    document.dispatchEvent(new Event("visibilitychange"));
    await flushPromises();

    expect(service.fetchUnreadCount).toHaveBeenCalledOnce();
  });
});
