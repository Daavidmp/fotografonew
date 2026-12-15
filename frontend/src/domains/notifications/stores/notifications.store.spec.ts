// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/notifications.service";
import { useNotificationsStore } from "./notifications.store";

vi.mock("../services/notifications.service");
vi.mock("~/shared/services/auth.service");

const notification = (id: string, read = false): service.NotificationDto => ({
  id,
  type: "LEVEL_UP",
  title: "t",
  body: "b",
  data: null,
  read,
  readAt: null,
  createdAt: "",
});

describe("notifications store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should keep the unread count", async () => {
    vi.mocked(service.fetchUnreadCount).mockResolvedValue(3);
    const store = useNotificationsStore();

    await store.loadUnreadCount();

    expect(store.unreadCount).toBe(3);
  });

  it("should keep the chosen filter when loading more pages", async () => {
    const full = Array.from({ length: 20 }, (_, i) => notification(`n${i}`));
    vi.mocked(service.fetchNotifications)
      .mockResolvedValueOnce(full)
      .mockResolvedValueOnce([notification("last")]);
    const store = useNotificationsStore();

    await store.load(true);
    expect(store.hasMore).toBe(true);
    await store.loadMore();

    expect(service.fetchNotifications).toHaveBeenLastCalledWith(true, 1, 20);
    expect(store.items).toHaveLength(21);
    expect(store.hasMore).toBe(false);
  });

  it("should mark one as read once and lower the counter, never below zero", async () => {
    vi.mocked(service.fetchNotifications).mockResolvedValue([notification("a")]);
    vi.mocked(service.fetchUnreadCount).mockResolvedValue(1);
    const store = useNotificationsStore();
    await store.load(false);
    await store.loadUnreadCount();

    await store.markRead("a");
    await store.markRead("a");

    expect(service.markNotificationRead).toHaveBeenCalledOnce();
    expect(store.items[0]?.read).toBe(true);
    expect(store.unreadCount).toBe(0);
  });

  it("should mark everything as read and zero the counter", async () => {
    vi.mocked(service.fetchNotifications).mockResolvedValue([notification("a"), notification("b")]);
    vi.mocked(service.fetchUnreadCount).mockResolvedValue(2);
    const store = useNotificationsStore();
    await store.load(false);
    await store.loadUnreadCount();

    await store.markAllRead();

    expect(store.items.every((item) => item.read)).toBe(true);
    expect(store.unreadCount).toBe(0);
  });
});
