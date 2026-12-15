import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const NOTIFICATIONS_URLS = {
  collection: "/api/notifications",
  unreadCount: "/api/notifications/unread-count",
  read: (id: string) => `/api/notifications/${id}/read`,
  readAll: "/api/notifications/read-all",
} as const;

export interface NotificationDto {
  id: string;
  /** CORRECTION_READY, NEW_MESSAGE, BADGE_AWARDED, BOOKING_*… */
  type: string;
  title: string;
  body: string;
  /** Ids the target screen needs (`correctionId`, `conversationId`…); may be empty. */
  data: Record<string, string> | null;
  read: boolean;
  readAt: string | null;
  createdAt: string;
}

export async function fetchNotifications(
  unreadOnly: boolean,
  page: number,
  size: number,
): Promise<NotificationDto[]> {
  return (
    await apiService.get<NotificationDto[]>(NOTIFICATIONS_URLS.collection, {
      params: { unreadOnly, page, size },
    })
  ).data;
}

/** The bell polls this; a failed poll must not toast every minute. */
export async function fetchUnreadCount(signal?: AbortSignal): Promise<number> {
  return (
    await apiService.get<{ count: number }>(NOTIFICATIONS_URLS.unreadCount, {
      signal,
      skipFeedbackInterceptor: true,
    })
  ).data.count;
}

export async function markNotificationRead(id: string): Promise<void> {
  await apiService.post(NOTIFICATIONS_URLS.read(id));
}

export async function markAllNotificationsRead(): Promise<void> {
  await apiService.post(NOTIFICATIONS_URLS.readAll);
}
