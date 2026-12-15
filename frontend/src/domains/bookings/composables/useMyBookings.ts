import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useBookingsStore } from "../stores/bookings.store";
import {
  bookingErrorMessage,
  toBookingView,
  type BookingView,
} from "../transformers/bookings.transformer";

/** "My bookings" and the cancel flow (confirmation, inline refusal when it is too late for a refund). */
export function useMyBookings() {
  const { t, te, d, n } = useI18n({ useScope: "global" });
  const store = useBookingsStore();
  const { mine } = storeToRefs(store);

  const views = computed(() =>
    mine.value.map((dto) => toBookingView(dto, "student", { t, te, d, n })),
  );

  const load = useAsyncState(() => store.loadMine());

  const cancelTarget = ref<BookingView | null>(null);
  const cancelling = useAsyncState(async () => {
    await store.cancel(cancelTarget.value!.id);
    cancelTarget.value = null;
  });
  const cancelError = computed(() =>
    cancelling.error.value ? bookingErrorMessage(cancelling.error.value, { t, te }) : null,
  );

  function askCancel(view: BookingView): void {
    cancelling.error.value = null;
    cancelTarget.value = view;
  }

  function dismissCancel(): void {
    cancelTarget.value = null;
  }

  return {
    views,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    load: load.execute,
    cancelTarget,
    askCancel,
    dismissCancel,
    confirmCancel: cancelling.execute,
    isCancelling: cancelling.isLoading,
    cancelError,
  };
}
