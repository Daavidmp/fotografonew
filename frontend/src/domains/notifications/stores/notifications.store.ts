import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  fetchNotifications,
  fetchUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
  type NotificationDto,
} from "../services/notifications.service";

const PAGE_SIZE = 20;

/** The inbox (paged, optionally unread only) and the unread counter the bell shows. */
export const useNotificationsStore = defineStore("notifications", () => {
  // ── State ──
  const items = ref<NotificationDto[]>([]);
  const unreadCount = ref(0);
  const page = ref(0);
  const unreadOnly = ref(false);
  /** The backend gives no total: a full page means there may be another one. */
  const hasMore = ref(false);

  // ── Actions ──
  async function loadUnreadCount(): Promise<void> {
    unreadCount.value = await fetchUnreadCount();
  }

  async function load(onlyUnread: boolean): Promise<void> {
    const list = await fetchNotifications(onlyUnread, 0, PAGE_SIZE);
    unreadOnly.value = onlyUnread;
    items.value = list;
    page.value = 0;
    hasMore.value = list.length === PAGE_SIZE;
  }

  async function loadMore(): Promise<void> {
    const next = page.value + 1;
    const list = await fetchNotifications(unreadOnly.value, next, PAGE_SIZE);
    items.value = [...items.value, ...list];
    page.value = next;
    hasMore.value = list.length === PAGE_SIZE;
  }

  async function markRead(id: string): Promise<void> {
    const item = items.value.find((candidate) => candidate.id === id);
    if (item?.read) return;
    await markNotificationRead(id);
    if (item) {
      item.read = true;
      unreadCount.value = Math.max(0, unreadCount.value - 1);
    }
  }

  async function markAllRead(): Promise<void> {
    await markAllNotificationsRead();
    for (const item of items.value) item.read = true;
    unreadCount.value = 0;
  }

  useSessionReset(() => {
    items.value = [];
    unreadCount.value = 0;
    page.value = 0;
    unreadOnly.value = false;
    hasMore.value = false;
  });

  return { items, unreadCount, hasMore, loadUnreadCount, load, loadMore, markRead, markAllRead };
});
