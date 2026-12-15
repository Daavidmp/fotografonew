import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAgendaStore } from "../stores/agenda.store";
import {
  agendaErrorMessage,
  toIntervals,
  toSlotRows,
  validateDrafts,
  type SlotDraft,
} from "../transformers/agenda.transformer";

/** Publishing one or several slots (rows of start/end), listing the future ones and deleting the free ones. */
export function useAgendaSlots() {
  const { t, te, d, n } = useI18n({ useScope: "global" });
  const store = useAgendaStore();
  const { slots } = storeToRefs(store);

  const rows = computed(() => toSlotRows(slots.value, { t, te, d, n }, Date.now()));

  let nextKey = 0;
  const drafts = ref<SlotDraft[]>([{ key: nextKey++, start: "", end: "" }]);
  const draftError = ref<string | null>(null);

  const load = useAsyncState(() => store.loadSlots());
  const publish = useAsyncState(async () => {
    await store.publishSlots(toIntervals(drafts.value));
    drafts.value = [{ key: nextKey++, start: "", end: "" }];
  });
  const remove = useAsyncState((id: string) => store.deleteSlot(id));

  const actionError = computed(() => {
    const failure = publish.error.value ?? remove.error.value;
    return failure ? agendaErrorMessage(failure, { t, te }) : null;
  });

  function addDraft(): void {
    drafts.value.push({ key: nextKey++, start: "", end: "" });
  }

  function removeDraft(key: number): void {
    drafts.value = drafts.value.filter((draft) => draft.key !== key);
    if (drafts.value.length === 0) addDraft();
  }

  async function submit(): Promise<void> {
    remove.error.value = null;
    draftError.value = validateDrafts(drafts.value, { t, te });
    if (draftError.value) return;
    await publish.execute();
  }

  return {
    rows,
    drafts,
    draftError,
    actionError,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    load: load.execute,
    isPublishing: publish.isLoading,
    addDraft,
    removeDraft,
    submit,
    remove: remove.execute,
  };
}
