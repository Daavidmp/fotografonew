import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAgendaStore } from "../stores/agenda.store";
import { agendaErrorMessage } from "../transformers/agenda.transformer";
import { toBookingView } from "../transformers/bookings.transformer";

/** The bookings people made with this teacher, and the three things the teacher does with them. */
export function useAgendaBookings() {
  const { t, te, d, n } = useI18n({ useScope: "global" });
  const store = useAgendaStore();
  const { bookings } = storeToRefs(store);

  const views = computed(() =>
    bookings.value.map((dto) => toBookingView(dto, "teacher", { t, te, d, n })),
  );

  const load = useAsyncState(() => store.loadBookings());
  const complete = useAsyncState((id: string) => store.complete(id));
  const noShow = useAsyncState((id: string) => store.noShow(id));
  const meetingUrl = useAsyncState((id: string, url: string) => store.saveMeetingUrl(id, url));

  const actionError = computed(() => {
    const failure = complete.error.value ?? noShow.error.value ?? meetingUrl.error.value;
    return failure ? agendaErrorMessage(failure, { t, te }) : null;
  });

  /** A new action clears the previous refusal so only the latest one is shown. */
  function clearError(): void {
    complete.error.value = null;
    noShow.error.value = null;
    meetingUrl.error.value = null;
  }

  return {
    views,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    load: load.execute,
    actionError,
    clearError,
    complete: complete.execute,
    noShow: noShow.execute,
    saveMeetingUrl: meetingUrl.execute,
  };
}
