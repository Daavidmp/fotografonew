// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { BookingDto } from "../services/bookings.service";
import {
  bookingErrorMessage,
  formatCountdown,
  remainingPaymentMs,
  toBookingView,
  type BookingsI18n,
} from "./bookings.transformer";

const i18n: BookingsI18n = {
  t: (key) => key,
  te: () => true,
  d: (value, format) => `${format}:${String(value)}`,
  n: (value, format) => `${format}:${value}`,
};

const booking: BookingDto = {
  id: "b1",
  slotId: "s1",
  status: "PENDING_PAYMENT",
  startsAt: "2026-12-20T10:00:00Z",
  endsAt: "2026-12-20T10:30:00Z",
  priceCents: 2550,
  currency: "EUR",
  meetingUrl: null,
  note: null,
  createdAt: "2026-12-15T10:00:00Z",
  cancelledAt: null,
  student: { id: "u1", displayName: "Ana", active: true },
  teacher: { id: "u2", displayName: "Luis", active: true },
  paymentId: null,
};

const failure = (status: number, detail?: string) => ({ response: { status, data: { detail } } });

describe("bookings.transformer", () => {
  it("should show the teacher to a student and the student to a teacher", () => {
    expect(toBookingView(booking, "student", i18n).counterpartName).toBe("Luis");
    expect(toBookingView(booking, "teacher", i18n).counterpartName).toBe("Ana");
  });

  it("should format the price in euros through the currency format and the dates through named formats", () => {
    const view = toBookingView(booking, "student", i18n);

    expect(view.priceLabel).toBe("currency:25.5");
    expect(view.dayLabel).toBe("weekday:2026-12-20T10:00:00Z");
    expect(view.timeLabel).toBe("time:2026-12-20T10:00:00Z - time:2026-12-20T10:30:00Z");
  });

  it("should map each status to its label and tone", () => {
    expect(toBookingView({ ...booking, status: "CONFIRMED" }, "student", i18n)).toMatchObject({
      statusLabel: "bookings.status.CONFIRMED",
      statusTone: "success",
    });
    expect(toBookingView({ ...booking, status: "NO_SHOW" }, "student", i18n).statusTone).toBe(
      "danger",
    );
  });

  it("should allow cancelling only while pending or confirmed", () => {
    const can = (status: BookingDto["status"]) =>
      toBookingView({ ...booking, status }, "student", i18n).canCancel;

    expect([
      can("PENDING_PAYMENT"),
      can("CONFIRMED"),
      can("COMPLETED"),
      can("CANCELLED"),
      can("NO_SHOW"),
    ]).toEqual([true, true, false, false, false]);
  });

  it("should let the teacher resolve only a confirmed booking", () => {
    expect(toBookingView({ ...booking, status: "CONFIRMED" }, "teacher", i18n).canResolve).toBe(
      true,
    );
    expect(toBookingView(booking, "teacher", i18n).canResolve).toBe(false);
  });

  it("should count 15 minutes from creation and never go negative", () => {
    const created = new Date(booking.createdAt).getTime();

    expect(remainingPaymentMs(booking.createdAt, created + 60_000)).toBe(14 * 60_000);
    expect(remainingPaymentMs(booking.createdAt, created + 20 * 60_000)).toBe(0);
  });

  it("should print a countdown as mm:ss", () => {
    expect(formatCountdown(14 * 60_000 + 5_000)).toBe("14:05");
    expect(formatCountdown(0)).toBe("00:00");
  });

  it("should explain a 422 with the backend's detail and a 409 with the conflict text", () => {
    expect(
      bookingErrorMessage(failure(422, "Solo puedes cancelar hasta 24 horas antes"), i18n),
    ).toBe("Solo puedes cancelar hasta 24 horas antes");
    expect(bookingErrorMessage(failure(409), i18n)).toBe("bookings.errors.conflict");
    expect(bookingErrorMessage(new Error("boom"), i18n)).toBe("generic.errors.unknown");
  });
});
