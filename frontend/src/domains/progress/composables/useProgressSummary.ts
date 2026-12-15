import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useProgressStore } from "../stores/progress.store";
import { toProgressView } from "../transformers/progress.transformer";

/** The signed-in person's progress as a view model; `load` fetches it and the language switch re-translates it. */
export function useProgressSummary() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useProgressStore();
  const { summary } = storeToRefs(store);

  const { isLoading, error, execute } = useAsyncState(() => store.loadSummary());

  const view = computed(() => (summary.value ? toProgressView(summary.value, { t, te, d }) : null));

  return { view, isLoading, hasError: computed(() => error.value !== null), load: execute };
}
