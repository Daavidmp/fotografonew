import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import { cancelBooking, createBooking, fetchMyBookings } from "../services/bookings.service";
import type { BookingDto } from "../services/bookings.service";

/** The signed-in person's own bookings (as a student), newest first. */
export const useBookingsStore = defineStore("bookings", () => {
  // ── State ──
  const mine = ref<BookingDto[]>([]);

  // ── Actions ──
  async function loadMine(): Promise<void> {
    mine.value = await fetchMyBookings();
  }

  async function book(slotId: string, note: string | null): Promise<BookingDto> {
    const booking = await createBooking(slotId, note);
    mine.value = [booking, ...mine.value];
    return booking;
  }

  async function cancel(id: string): Promise<void> {
    const cancelled = await cancelBooking(id);
    mine.value = mine.value.map((booking) => (booking.id === id ? cancelled : booking));
  }

  useSessionReset(() => {
    mine.value = [];
  });

  return { mine, loadMine, book, cancel };
});
