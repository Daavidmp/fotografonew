import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import { push } from "~/shared/infrastructure/navigation";
import * as service from "../services/notifications.service";
import NotificationsPage from "./NotificationsPage.vue";

vi.mock("../services/notifications.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));

const notification = (
  id: string,
  over: Partial<service.NotificationDto> = {},
): service.NotificationDto => ({
  id,
  type: "CORRECTION_READY",
  title: `Título ${id}`,
  body: "Cuerpo",
  data: { correctionId: "c9" },
  read: false,
  readAt: null,
  createdAt: "2026-12-01T10:00:00Z",
  ...over,
});

async function mountPage() {
  const wrapper = mount(NotificationsPage, { global: { plugins: [createPinia()] } });
  await flushPromises();
  return wrapper;
}

describe("NotificationsPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchUnreadCount).mockResolvedValue(2);
    vi.mocked(service.fetchNotifications).mockResolvedValue([
      notification("n1"),
      notification("n2", { read: true }),
    ]);
  });

  it("should list the notifications and tell unread from read", async () => {
    const wrapper = await mountPage();

    expect(wrapper.find('[data-testid="notifications--item-n1-title-txt"]').text()).toBe(
      "Título n1",
    );
    expect(wrapper.find('[data-testid="notifications--item-n1-unread-misc"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="notifications--item-n2-unread-misc"]').exists()).toBe(false);
  });

  it("should mark an unread one as read and navigate to its target when opened", async () => {
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="notifications--item-n1-btn"]').trigger("click");
    await flushPromises();

    expect(service.markNotificationRead).toHaveBeenCalledWith("n1");
    expect(push).toHaveBeenCalledWith("/corrections/c9");
  });

  it("should not call the backend again for one already read, and not navigate when there is no target", async () => {
    vi.mocked(service.fetchNotifications).mockResolvedValue([
      notification("n3", { read: true, type: "OTHER", data: null }),
    ]);
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="notifications--item-n3-btn"]').trigger("click");
    await flushPromises();

    expect(service.markNotificationRead).not.toHaveBeenCalled();
    expect(push).not.toHaveBeenCalled();
  });

  it("should reload only the unread ones when the filter changes", async () => {
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="notifications--page--filter-unread-btn"]').trigger("click");
    await flushPromises();

    expect(service.fetchNotifications).toHaveBeenLastCalledWith(true, 0, 20);
  });

  it("should mark all as read", async () => {
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="notifications--page--mark-all-btn"]').trigger("click");
    await flushPromises();

    expect(service.markAllNotificationsRead).toHaveBeenCalledOnce();
    expect(wrapper.find('[data-testid="notifications--item-n1-unread-misc"]').exists()).toBe(false);
  });
});
