import type { NotificationDto } from "../services/notifications.service";

export interface NotificationView {
  id: string;
  title: string;
  body: string;
  dateLabel: string;
  read: boolean;
  /** Where opening it leads, or `null` for a type (or a payload) with no screen. */
  target: string | null;
}

const MAX_SHOWN_COUNT = 9;

/** The route an opened notification goes to; a missing id in `data` means no navigation rather than a broken link. */
export function notificationTarget(
  type: string,
  data: Record<string, string> | null,
): string | null {
  if (type === "CORRECTION_ACCEPTED" || type === "CORRECTION_READY") {
    return data?.correctionId ? `/corrections/${data.correctionId}` : null;
  }
  if (type === "NEW_MESSAGE") return data?.conversationId ? `/chat/${data.conversationId}` : null;
  if (type === "BADGE_AWARDED" || type === "LEVEL_UP") return "/progress";
  if (type.startsWith("BOOKING_")) return "/bookings";
  return null;
}

export function toNotificationView(dto: NotificationDto, i18n: I18nLike): NotificationView {
  return {
    id: dto.id,
    title: dto.title,
    body: dto.body,
    dateLabel: i18n.d ? i18n.d(dto.createdAt, "dateTime") : dto.createdAt,
    read: dto.read,
    target: notificationTarget(dto.type, dto.data),
  };
}

/** The bell's counter: nothing for zero, "9+" past nine. */
export function unreadCountLabel(count: number): string {
  if (count <= 0) return "";
  return count > MAX_SHOWN_COUNT ? `${MAX_SHOWN_COUNT}+` : String(count);
}
