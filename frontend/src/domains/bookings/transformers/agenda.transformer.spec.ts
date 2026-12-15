// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { MySlotDto, StaffProfileDto } from "../services/bookings.service";
import {
  agendaErrorMessage,
  emptyProfileForm,
  eurosToCents,
  toIntervals,
  toIsoUtc,
  toProfileForm,
  toProfileRequest,
  toSlotRows,
  validateDrafts,
  validateProfile,
} from "./agenda.transformer";
import type { BookingsI18n } from "./bookings.transformer";

const i18n: BookingsI18n = {
  t: (key) => key,
  te: () => true,
  d: (value, format) => `${format}:${String(value)}`,
  n: (value, format) => `${format}:${value}`,
};

const profile: StaffProfileDto = {
  userId: "t1",
  headline: "Retratista",
  bio: null,
  acceptsCorrections: true,
  acceptsBookings: true,
  sessionPriceCents: 2550,
  sessionMinutes: 45,
  topics: ["LIGHT"],
};

describe("agenda.transformer", () => {
  it("should show the price in euros in the form and send it back in cents", () => {
    const form = toProfileForm(profile);

    expect(form.priceEuros).toBe("25.5");
    expect(toProfileRequest(form).sessionPriceCents).toBe(2550);
  });

  it("should accept a comma as decimal separator and reject text and negatives", () => {
    expect(eurosToCents("25,50")).toBe(2550);
    expect(eurosToCents("")).toBeNull();
    expect(eurosToCents("abc")).toBeNull();
    expect(eurosToCents("-3")).toBeNull();
  });

  it("should send no price and a null bio when the teacher left them empty", () => {
    const request = toProfileRequest({ ...emptyProfileForm(), headline: " Hola ", bio: "  " });

    expect(request).toMatchObject({
      headline: "Hola",
      bio: null,
      sessionPriceCents: null,
      sessionMinutes: 30,
    });
  });

  it("should require a headline and a sane price and length", () => {
    const errors = validateProfile(
      { ...emptyProfileForm(), priceEuros: "x", sessionMinutes: "900" },
      i18n,
    );

    expect(Object.keys(errors).sort()).toEqual(["headline", "priceEuros", "sessionMinutes"]);
  });

  it("should convert a datetime-local value to the ISO UTC instant of that local time", () => {
    expect(toIsoUtc("2026-12-20T10:00")).toBe(new Date(2026, 11, 20, 10, 0).toISOString());
  });

  it("should build the intervals of every draft in ISO UTC", () => {
    const [interval] = toIntervals([
      { key: 0, start: "2026-12-20T10:00", end: "2026-12-20T10:30" },
    ]);

    expect(interval).toEqual({
      startsAt: new Date(2026, 11, 20, 10, 0).toISOString(),
      endsAt: new Date(2026, 11, 20, 10, 30).toISOString(),
    });
  });

  it("should refuse incomplete drafts and drafts that end before they start", () => {
    expect(validateDrafts([{ key: 0, start: "", end: "" }], i18n)).toBe(
      "bookings.agenda.slots.errors.incomplete",
    );
    expect(
      validateDrafts([{ key: 0, start: "2026-12-20T11:00", end: "2026-12-20T10:00" }], i18n),
    ).toBe("bookings.agenda.slots.errors.order");
    expect(
      validateDrafts([{ key: 0, start: "2026-12-20T10:00", end: "2026-12-20T10:30" }], i18n),
    ).toBeNull();
  });

  it("should list only future, non-cancelled slots, deletable only when free", () => {
    const now = new Date("2026-12-15T10:00:00Z").getTime();
    const slot = (id: string, startsAt: string, status: MySlotDto["status"]): MySlotDto => ({
      id,
      startsAt,
      endsAt: new Date(new Date(startsAt).getTime() + 30 * 60_000).toISOString(),
      status,
      bookingId: status === "BOOKED" ? "b" : null,
      bookingStatus: status === "BOOKED" ? "CONFIRMED" : null,
    });

    const rows = toSlotRows(
      [
        slot("past", "2026-12-14T10:00:00Z", "OPEN"),
        slot("gone", "2026-12-20T10:00:00Z", "CANCELLED"),
        slot("taken", "2026-12-21T10:00:00Z", "BOOKED"),
        slot("free", "2026-12-20T12:00:00Z", "OPEN"),
      ],
      i18n,
      now,
    );

    expect(rows.map((row) => [row.id, row.canDelete])).toEqual([
      ["free", true],
      ["taken", false],
    ]);
    expect(rows[1]!.bookingLabel).toBe("bookings.status.CONFIRMED");
  });

  it("should explain an overlap (409) with the agenda conflict text", () => {
    expect(agendaErrorMessage({ response: { status: 409 } }, i18n)).toBe(
      "bookings.agenda.errors.conflict",
    );
    expect(
      agendaErrorMessage(
        { response: { status: 400, data: { detail: "El hueco debe empezar en el futuro" } } },
        i18n,
      ),
    ).toBe("El hueco debe empezar en el futuro");
  });
});
