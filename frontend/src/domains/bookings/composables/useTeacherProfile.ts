import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { push } from "~/shared/infrastructure/navigation";
import { errorStatus } from "~/shared/transformers/apiError.transformer";
import { useBookingsStore } from "../stores/bookings.store";
import { useTeachersStore } from "../stores/teachers.store";
import { bookErrorMessage, toTeacherProfileView } from "../transformers/teachers.transformer";

const HTTP_CONFLICT = 409;

export interface SelectedSlot {
  id: string;
  label: string;
}

/** A teacher's profile and the booking flow: pick a slot, confirm with an optional note, land on /bookings. */
export function useTeacherProfile(teacherId: () => string) {
  const { t, te, d, n } = useI18n({ useScope: "global" });
  const teachers = useTeachersStore();
  const bookings = useBookingsStore();
  const { teacher } = storeToRefs(teachers);

  const profile = computed(() =>
    teacher.value ? toTeacherProfileView(teacher.value, { t, te, d, n }) : null,
  );

  const load = useAsyncState(() => teachers.loadTeacher(teacherId()));
  const refresh = useAsyncState(() => teachers.refreshTeacher(teacherId()));

  const selected = ref<SelectedSlot | null>(null);
  const note = ref("");

  const booking = useAsyncState(async () => {
    const created = await bookings.book(selected.value!.id, note.value.trim() || null);
    await push({ path: "/bookings", query: { highlight: created.id } });
  });
  const bookError = computed(() =>
    booking.error.value ? bookErrorMessage(booking.error.value, { t, te }) : null,
  );

  function select(slot: SelectedSlot): void {
    booking.error.value = null;
    note.value = "";
    selected.value = slot;
  }

  function cancelSelection(): void {
    selected.value = null;
  }

  /** On a taken slot (409) the profile is read again so the list stops offering it; the notice stays inline. */
  async function confirm(): Promise<void> {
    const created = await booking.execute();
    if (created === undefined && errorStatus(booking.error.value) === HTTP_CONFLICT) {
      selected.value = null;
      await refresh.execute();
    }
  }

  return {
    profile,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    load: load.execute,
    selected,
    note,
    select,
    cancelSelection,
    confirm,
    isBooking: booking.isLoading,
    bookError,
  };
}
