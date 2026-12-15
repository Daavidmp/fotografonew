import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  addSlots,
  completeBooking,
  fetchMySlots,
  fetchStaffProfile,
  fetchTeachingBookings,
  markNoShow,
  removeSlot,
  saveStaffProfile,
  setMeetingUrl,
} from "../services/bookings.service";
import type {
  BookingDto,
  MySlotDto,
  SlotIntervalDto,
  StaffProfileDto,
  StaffProfileRequest,
} from "../services/bookings.service";

/** The teacher's own side: profile, published slots and the bookings people made with them. */
export const useAgendaStore = defineStore("agenda", () => {
  // ── State ──
  const profile = ref<StaffProfileDto | null>(null);
  const slots = ref<MySlotDto[]>([]);
  const bookings = ref<BookingDto[]>([]);

  // ── Actions ──
  async function loadProfile(): Promise<void> {
    profile.value = await fetchStaffProfile();
  }

  async function saveProfile(request: StaffProfileRequest): Promise<void> {
    profile.value = await saveStaffProfile(request);
  }

  async function loadSlots(): Promise<void> {
    slots.value = await fetchMySlots();
  }

  /** The add response lacks booking info, so the list is read again. */
  async function publishSlots(intervals: SlotIntervalDto[]): Promise<void> {
    await addSlots(intervals);
    await loadSlots();
  }

  async function deleteSlot(id: string): Promise<void> {
    await removeSlot(id);
    slots.value = slots.value.filter((slot) => slot.id !== id);
  }

  async function loadBookings(): Promise<void> {
    bookings.value = await fetchTeachingBookings();
  }

  function replace(updated: BookingDto): void {
    bookings.value = bookings.value.map((booking) =>
      booking.id === updated.id ? updated : booking,
    );
  }

  async function complete(id: string): Promise<void> {
    replace(await completeBooking(id));
  }

  async function noShow(id: string): Promise<void> {
    replace(await markNoShow(id));
  }

  async function saveMeetingUrl(id: string, url: string): Promise<void> {
    replace(await setMeetingUrl(id, url));
  }

  useSessionReset(() => {
    profile.value = null;
    slots.value = [];
    bookings.value = [];
  });

  return {
    profile,
    slots,
    bookings,
    loadProfile,
    saveProfile,
    loadSlots,
    publishSlots,
    deleteSlot,
    loadBookings,
    complete,
    noShow,
    saveMeetingUrl,
  };
});
