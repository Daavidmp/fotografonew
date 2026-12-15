// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import type { BookingDto, MySlotDto } from "../services/bookings.service";
import { useAgendaStore } from "./agenda.store";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");

describe("agenda store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should read the slots again after publishing, since the response lacks booking info", async () => {
    vi.mocked(service.addSlots).mockResolvedValue([]);
    vi.mocked(service.fetchMySlots).mockResolvedValue([{ id: "s1" } as MySlotDto]);
    const store = useAgendaStore();

    await store.publishSlots([{ startsAt: "a", endsAt: "b" }]);

    expect(service.addSlots).toHaveBeenCalledOnce();
    expect(store.slots.map((slot) => slot.id)).toEqual(["s1"]);
  });

  it("should drop a deleted slot from the list", async () => {
    vi.mocked(service.fetchMySlots).mockResolvedValue([{ id: "s1" }, { id: "s2" }] as MySlotDto[]);
    vi.mocked(service.removeSlot).mockResolvedValue();
    const store = useAgendaStore();
    await store.loadSlots();

    await store.deleteSlot("s1");

    expect(store.slots.map((slot) => slot.id)).toEqual(["s2"]);
  });

  it("should replace a booking by what the backend returns after completing it", async () => {
    vi.mocked(service.fetchTeachingBookings).mockResolvedValue([
      { id: "b1", status: "CONFIRMED" },
    ] as BookingDto[]);
    vi.mocked(service.completeBooking).mockResolvedValue({
      id: "b1",
      status: "COMPLETED",
    } as BookingDto);
    const store = useAgendaStore();
    await store.loadBookings();

    await store.complete("b1");

    expect(store.bookings[0]!.status).toBe("COMPLETED");
  });
});
