import { errorStatus } from "~/shared/transformers/apiError.transformer";
import type { SlotDto, TeacherDetailDto, TeacherSummaryDto } from "../services/bookings.service";
import { bookingErrorMessage, type BookingsI18n } from "./bookings.transformer";

/** The backend's topic catalogue (`topics` reference table); labels live in the locale files. */
export const TOPIC_CODES = [
  "FRAMING",
  "LIGHT",
  "FOCUS",
  "COLOR",
  "RETOUCH",
  "EXPOSURE",
  "ISO",
  "APERTURE",
  "SHUTTER",
  "COMPOSITION",
  "POSTPRODUCTION",
] as const;

const HTTP_CONFLICT = 409;

/** Filter options: "all topics" (empty id) first. */
export function topicOptions(i18n: I18nLike): OptionsCollection {
  return [
    { id: "", label: i18n.t("bookings.teachers.allTopics") },
    ...TOPIC_CODES.map((code) => ({ id: code, label: i18n.t(`bookings.topics.${code}`) })),
  ];
}

function topicLabels(codes: string[], i18n: I18nLike): string[] {
  return codes.map((code) =>
    i18n.te(`bookings.topics.${code}`) ? i18n.t(`bookings.topics.${code}`) : code,
  );
}

function priceLabel(cents: number | null, i18n: BookingsI18n): string {
  return cents === null
    ? i18n.t("bookings.teachers.priceUndefined")
    : i18n.n(cents / 100, "currency");
}

export interface TeacherCardView {
  id: string;
  name: string;
  /** Profile photo, `null` shows the initials. */
  avatarUrl: string | null;
  headline: string;
  priceLabel: string;
  minutesLabel: string;
  topics: string[];
  nextSlotLabel: string;
}

export function toTeacherCardView(dto: TeacherSummaryDto, i18n: BookingsI18n): TeacherCardView {
  return {
    id: dto.userId,
    name: dto.displayName,
    avatarUrl: dto.avatarUrl ?? null,
    headline: dto.headline,
    priceLabel: priceLabel(dto.sessionPriceCents, i18n),
    minutesLabel: i18n.t("bookings.teachers.minutes", { minutes: dto.sessionMinutes }),
    topics: topicLabels(dto.topics, i18n),
    nextSlotLabel: dto.nextSlotAt
      ? i18n.t("bookings.teachers.nextSlot", {
          date: i18n.d ? i18n.d(dto.nextSlotAt, "dateTime") : dto.nextSlotAt,
        })
      : i18n.t("bookings.teachers.noSlots"),
  };
}

export interface SlotDayView {
  /** Local calendar day, `YYYY-MM-DD`: stable key for the group. */
  key: string;
  label: string;
  slots: Array<{ id: string; timeLabel: string }>;
}

function localDayKey(date: Date): string {
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** Groups open slots by local day, days and slots in time order. */
export function groupSlotsByDay(slots: SlotDto[], i18n: I18nLike): SlotDayView[] {
  const date = (value: string, format: string) => (i18n.d ? i18n.d(value, format) : value);
  const days = new Map<string, SlotDayView>();
  for (const slot of [...slots].sort((a, b) => a.startsAt.localeCompare(b.startsAt))) {
    const key = localDayKey(new Date(slot.startsAt));
    const day = days.get(key) ?? { key, label: date(slot.startsAt, "weekday"), slots: [] };
    day.slots.push({
      id: slot.id,
      timeLabel: `${date(slot.startsAt, "time")} - ${date(slot.endsAt, "time")}`,
    });
    days.set(key, day);
  }
  return [...days.values()];
}

export interface TeacherProfileView extends Omit<TeacherCardView, "nextSlotLabel"> {
  bio: string | null;
  /** The teacher has not set a price: nobody can book yet. */
  isBookable: boolean;
  days: SlotDayView[];
}

export function toTeacherProfileView(
  dto: TeacherDetailDto,
  i18n: BookingsI18n,
): TeacherProfileView {
  const card = toTeacherCardView({ ...dto, nextSlotAt: null }, i18n);
  return {
    id: card.id,
    name: card.name,
    avatarUrl: card.avatarUrl,
    headline: card.headline,
    priceLabel: card.priceLabel,
    minutesLabel: card.minutesLabel,
    topics: card.topics,
    bio: dto.bio,
    isBookable: dto.sessionPriceCents !== null,
    days: groupSlotsByDay(dto.openSlots, i18n),
  };
}

/** A taken slot has its own wording; every other refusal reads like any booking action. */
export function bookErrorMessage(error: unknown, i18n: I18nLike): string {
  return errorStatus(error) === HTTP_CONFLICT
    ? i18n.t("bookings.errors.slotTaken")
    : bookingErrorMessage(error, i18n);
}
