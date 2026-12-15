import { errorDetail, errorStatus } from "~/shared/transformers/apiError.transformer";
import type {
  MySlotDto,
  SlotIntervalDto,
  StaffProfileDto,
  StaffProfileRequest,
} from "../services/bookings.service";
import type { BookingsI18n } from "./bookings.transformer";

const HTTP_BAD_REQUEST = 400;
const HTTP_CONFLICT = 409;
const HTTP_UNPROCESSABLE = 422;
const DEFAULT_SESSION_MINUTES = 30;

/** What the profile form edits: text inputs hold strings, the price is in euros. */
export interface ProfileFormValues {
  headline: string;
  bio: string;
  acceptsCorrections: boolean;
  acceptsBookings: boolean;
  priceEuros: string;
  sessionMinutes: string;
  topics: string[];
}

export function emptyProfileForm(): ProfileFormValues {
  return {
    headline: "",
    bio: "",
    acceptsCorrections: false,
    acceptsBookings: false,
    priceEuros: "",
    sessionMinutes: String(DEFAULT_SESSION_MINUTES),
    topics: [],
  };
}

export function toProfileForm(dto: StaffProfileDto): ProfileFormValues {
  return {
    headline: dto.headline,
    bio: dto.bio ?? "",
    acceptsCorrections: dto.acceptsCorrections,
    acceptsBookings: dto.acceptsBookings,
    priceEuros: dto.sessionPriceCents === null ? "" : String(dto.sessionPriceCents / 100),
    sessionMinutes: String(dto.sessionMinutes),
    topics: [...dto.topics],
  };
}

/** Euros typed by a person (comma or dot) to cents; `null` when empty or not a number. */
export function eurosToCents(text: string): number | null {
  const value = Number(text.trim().replace(",", "."));
  return text.trim() === "" || !Number.isFinite(value) || value < 0
    ? null
    : Math.round(value * 100);
}

export function toProfileRequest(values: ProfileFormValues): StaffProfileRequest {
  return {
    headline: values.headline.trim(),
    bio: values.bio.trim() || null,
    acceptsCorrections: values.acceptsCorrections,
    acceptsBookings: values.acceptsBookings,
    sessionPriceCents: eurosToCents(values.priceEuros),
    sessionMinutes: Number(values.sessionMinutes) || DEFAULT_SESSION_MINUTES,
    topics: values.topics,
  };
}

/** The profile fields a person can get wrong before sending; keyed by field. */
export function validateProfile(
  values: ProfileFormValues,
  i18n: I18nLike,
): Partial<Record<"headline" | "priceEuros" | "sessionMinutes", string>> {
  const errors: Partial<Record<"headline" | "priceEuros" | "sessionMinutes", string>> = {};
  if (!values.headline.trim()) errors.headline = i18n.t("bookings.agenda.profile.errors.headline");
  if (values.priceEuros.trim() !== "" && eurosToCents(values.priceEuros) === null) {
    errors.priceEuros = i18n.t("bookings.agenda.profile.errors.price");
  }
  const minutes = Number(values.sessionMinutes);
  if (!Number.isInteger(minutes) || minutes < 1 || minutes > 480) {
    errors.sessionMinutes = i18n.t("bookings.agenda.profile.errors.minutes");
  }
  return errors;
}

/** A `datetime-local` value (local wall time, no zone) to the ISO-8601 UTC instant the backend wants. */
export function toIsoUtc(localValue: string): string {
  return new Date(localValue).toISOString();
}

export interface SlotDraft {
  key: number;
  start: string;
  end: string;
}

export function validateDrafts(drafts: SlotDraft[], i18n: I18nLike): string | null {
  for (const draft of drafts) {
    if (!draft.start || !draft.end) return i18n.t("bookings.agenda.slots.errors.incomplete");
    if (new Date(draft.end) <= new Date(draft.start))
      return i18n.t("bookings.agenda.slots.errors.order");
  }
  return null;
}

export function toIntervals(drafts: SlotDraft[]): SlotIntervalDto[] {
  return drafts.map((draft) => ({ startsAt: toIsoUtc(draft.start), endsAt: toIsoUtc(draft.end) }));
}

export interface SlotRowView {
  id: string;
  dayLabel: string;
  timeLabel: string;
  isBooked: boolean;
  /** Label of the booking state when the slot is taken, else empty. */
  bookingLabel: string;
  /** Only a free slot can be deleted. */
  canDelete: boolean;
}

/** Future slots only (the backend lists them all, cancelled ones included), soonest first. */
export function toSlotRows(slots: MySlotDto[], i18n: BookingsI18n, now: number): SlotRowView[] {
  const date = (value: string, format: string) => (i18n.d ? i18n.d(value, format) : value);
  return slots
    .filter((slot) => slot.status !== "CANCELLED" && new Date(slot.endsAt).getTime() > now)
    .sort((a, b) => a.startsAt.localeCompare(b.startsAt))
    .map((slot) => ({
      id: slot.id,
      dayLabel: date(slot.startsAt, "weekday"),
      timeLabel: `${date(slot.startsAt, "time")} - ${date(slot.endsAt, "time")}`,
      isBooked: slot.status === "BOOKED",
      bookingLabel: slot.bookingStatus ? i18n.t(`bookings.status.${slot.bookingStatus}`) : "",
      canDelete: slot.status === "OPEN",
    }));
}

/** Inline message for the agenda's writes: overlap/state conflicts and the backend's own rule text. */
export function agendaErrorMessage(error: unknown, i18n: I18nLike): string {
  const status = errorStatus(error);
  if (status === HTTP_CONFLICT) return i18n.t("bookings.agenda.errors.conflict");
  if (status === HTTP_BAD_REQUEST || status === HTTP_UNPROCESSABLE) {
    return errorDetail(error) ?? i18n.t("generic.errors.badRequest");
  }
  return i18n.t("generic.errors.unknown");
}
