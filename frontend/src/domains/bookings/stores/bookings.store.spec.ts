// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import type { BookingDto } from "../services/bookings.service";
import { useBookingsStore } from "./bookings.store";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");

const booking = (id: string, status: BookingDto["status"] = "PENDING_PAYMENT") =>
  ({ id, status }) as BookingDto;

describe("bookings store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should put a new booking first in my bookings", async () => {
    vi.mocked(service.fetchMyBookings).mockResolvedValue([booking("old")]);
    vi.mocked(service.createBooking).mockResolvedValue(booking("new"));
    const store = useBookingsStore();
    await store.loadMine();

    const created = await store.book("slot", null);

    expect(created.id).toBe("new");
    expect(store.mine.map((entry) => entry.id)).toEqual(["new", "old"]);
  });

  it("should replace a booking by the cancelled version the backend returns", async () => {
    vi.mocked(service.fetchMyBookings).mockResolvedValue([booking("a"), booking("b")]);
    vi.mocked(service.cancelBooking).mockResolvedValue(booking("a", "CANCELLED"));
    const store = useBookingsStore();
    await store.loadMine();

    await store.cancel("a");

    expect(store.mine.map((entry) => entry.status)).toEqual(["CANCELLED", "PENDING_PAYMENT"]);
  });
});
