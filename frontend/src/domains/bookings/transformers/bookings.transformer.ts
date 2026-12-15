import { errorDetail, errorStatus } from "~/shared/transformers/apiError.transformer";
import type { BookingDto, BookingStatusDto } from "../services/bookings.service";

/** The kernel's `I18nLike` plus `n`: prices go through the named `currency` number format. */
export interface BookingsI18n extends I18nLike {
  n: (value: number, format: string) => string;
}

type Tone = "neutral" | "accent" | "success" | "warning" | "danger";

/** An unpaid booking releases its slot after this long (the backend sweeps them, see its README). */
export const PAYMENT_WINDOW_MS = 15 * 60_000;

const STATUS_TONE: Record<BookingStatusDto, Tone> = {
  PENDING_PAYMENT: "warning",
  CONFIRMED: "success",
  COMPLETED: "accent",
  CANCELLED: "neutral",
  NO_SHOW: "danger",
};

const HTTP_BAD_REQUEST = 400;
const HTTP_CONFLICT = 409;
const HTTP_UNPROCESSABLE = 422;

export interface BookingView {
  id: string;
  status: BookingStatusDto;
  statusLabel: string;
  statusTone: Tone;
  /** Who is on the other side: the teacher for a student, the student for a teacher. */
  counterpartName: string;
  dayLabel: string;
  timeLabel: string;
  priceLabel: string;
  meetingUrl: string | null;
  note: string | null;
  createdAt: string;
  isPendingPayment: boolean;
  /** Pending or confirmed: the only states the backend lets be cancelled. */
  canCancel: boolean;
  /** Confirmed: the teacher can mark it completed or a no-show. */
  canResolve: boolean;
  /** Pending or confirmed: the teacher can still set the video-call link. */
  canEditUrl: boolean;
}

export function toBookingView(
  dto: BookingDto,
  perspective: "student" | "teacher",
  i18n: BookingsI18n,
): BookingView {
  const date = (value: string, format: string) => (i18n.d ? i18n.d(value, format) : value);
  const open = dto.status === "PENDING_PAYMENT" || dto.status === "CONFIRMED";
  return {
    id: dto.id,
    status: dto.status,
    statusLabel: i18n.t(`bookings.status.${dto.status}`),
    statusTone: STATUS_TONE[dto.status],
    counterpartName: perspective === "student" ? dto.teacher.displayName : dto.student.displayName,
    dayLabel: date(dto.startsAt, "weekday"),
    timeLabel: `${date(dto.startsAt, "time")} - ${date(dto.endsAt, "time")}`,
    priceLabel: i18n.n(dto.priceCents / 100, "currency"),
    meetingUrl: dto.meetingUrl,
    note: dto.note,
    createdAt: dto.createdAt,
    isPendingPayment: dto.status === "PENDING_PAYMENT",
    canCancel: open,
    canResolve: dto.status === "CONFIRMED",
    canEditUrl: open,
  };
}

/** Milliseconds left to pay a booking created at `createdAt`; never negative. */
export function remainingPaymentMs(createdAt: string, now: number): number {
  return Math.max(0, new Date(createdAt).getTime() + PAYMENT_WINDOW_MS - now);
}

/** `mm:ss` of a duration in milliseconds. */
export function formatCountdown(ms: number): string {
  const totalSeconds = Math.ceil(ms / 1000);
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
}

/** The inline message for a refused booking action: the backend's own Spanish detail where it explains the rule. */
export function bookingErrorMessage(error: unknown, i18n: I18nLike): string {
  const status = errorStatus(error);
  if (status === HTTP_UNPROCESSABLE) return errorDetail(error) ?? i18n.t("bookings.errors.rule");
  if (status === HTTP_BAD_REQUEST) return errorDetail(error) ?? i18n.t("generic.errors.badRequest");
  if (status === HTTP_CONFLICT) return i18n.t("bookings.errors.conflict");
  return i18n.t("generic.errors.unknown");
}
