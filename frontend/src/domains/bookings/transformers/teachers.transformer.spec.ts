// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { SlotDto, TeacherSummaryDto } from "../services/bookings.service";
import type { BookingsI18n } from "./bookings.transformer";
import {
  bookErrorMessage,
  groupSlotsByDay,
  toTeacherCardView,
  topicOptions,
} from "./teachers.transformer";

const i18n: BookingsI18n = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: (key) => !key.endsWith("UNKNOWN"),
  d: (value, format) => `${format}:${String(value)}`,
  n: (value, format) => `${format}:${value}`,
};

const summary: TeacherSummaryDto = {
  userId: "t1",
  displayName: "Luis",
  headline: "Retratista",
  sessionPriceCents: 3000,
  sessionMinutes: 45,
  topics: ["LIGHT", "UNKNOWN"],
  nextSlotAt: "2026-12-20T10:00:00Z",
};

// Midday UTC keeps each slot on the same calendar day in any timezone the specs may run in.
const slot = (id: string, startsAt: string, endsAt: string): SlotDto => ({
  id,
  staffId: "t1",
  startsAt,
  endsAt,
  status: "OPEN",
});

describe("teachers.transformer", () => {
  it("should show the price in euros and the topics translated, keeping an unknown code as is", () => {
    const card = toTeacherCardView(summary, i18n);

    expect(card.priceLabel).toBe("currency:30");
    expect(card.topics).toEqual(["bookings.topics.LIGHT", "UNKNOWN"]);
  });

  it("should say the price is to be defined when the teacher has none", () => {
    expect(toTeacherCardView({ ...summary, sessionPriceCents: null }, i18n).priceLabel).toBe(
      "bookings.teachers.priceUndefined",
    );
  });

  it("should say there are no free slots when there is no next slot", () => {
    expect(toTeacherCardView({ ...summary, nextSlotAt: null }, i18n).nextSlotLabel).toBe(
      "bookings.teachers.noSlots",
    );
  });

  it("should offer all topics first and then the catalogue", () => {
    const options = topicOptions(i18n);

    expect(options[0]).toEqual({ id: "", label: "bookings.teachers.allTopics" });
    expect(options.map((option) => option.id)).toContain("POSTPRODUCTION");
  });

  it("should group slots by day in time order", () => {
    const days = groupSlotsByDay(
      [
        slot("c", "2026-12-21T12:00:00Z", "2026-12-21T12:30:00Z"),
        slot("b", "2026-12-20T14:00:00Z", "2026-12-20T14:30:00Z"),
        slot("a", "2026-12-20T12:00:00Z", "2026-12-20T12:30:00Z"),
      ],
      i18n,
    );

    expect(days.map((day) => day.slots.map((entry) => entry.id))).toEqual([["a", "b"], ["c"]]);
    expect(days[0]!.label).toBe("weekday:2026-12-20T12:00:00Z");
  });

  it("should give a taken slot its own message and defer the rest to the booking errors", () => {
    expect(bookErrorMessage({ response: { status: 409 } }, i18n)).toBe("bookings.errors.slotTaken");
    expect(
      bookErrorMessage(
        { response: { status: 422, data: { detail: "No puedes reservar tu propio hueco" } } },
        i18n,
      ),
    ).toBe("No puedes reservar tu propio hueco");
  });
});
