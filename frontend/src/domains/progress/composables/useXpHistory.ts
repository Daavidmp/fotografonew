import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useProgressStore } from "../stores/progress.store";
import { toXpEntryView } from "../transformers/progress.transformer";

/** The XP ledger as view models, with the first page and "load more". */
export function useXpHistory() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useProgressStore();
  const { xpEntries, hasMoreXp } = storeToRefs(store);

  const first = useAsyncState(() => store.loadXp());
  const more = useAsyncState(() => store.loadMoreXp());

  const entries = computed(() =>
    xpEntries.value.map((entry) => toXpEntryView(entry, { t, te, d })),
  );

  return {
    entries,
    hasMore: hasMoreXp,
    isLoading: first.isLoading,
    isLoadingMore: more.isLoading,
    hasError: computed(() => first.error.value !== null || more.error.value !== null),
    load: first.execute,
    loadMore: more.execute,
  };
}
