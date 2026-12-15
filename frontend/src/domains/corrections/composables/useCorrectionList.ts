import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useCorrectionsStore } from "../stores/corrections.store";
import { toCorrectionSummaryView } from "../transformers/corrections.transformer";

/** My corrections as a paged list ("load more") and as the short recent strip. */
export function useCorrectionList() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useCorrectionsStore();
  const { items, recent, hasMore } = storeToRefs(store);

  const views = computed(() =>
    items.value.map((dto) => toCorrectionSummaryView(dto, { t, te, d })),
  );
  const recentViews = computed(() =>
    recent.value.map((dto) => toCorrectionSummaryView(dto, { t, te, d })),
  );

  const first = useAsyncState(() => store.loadFirst());
  const more = useAsyncState(() => store.loadMore());
  const latest = useAsyncState(() => store.loadRecent());

  return {
    views,
    recentViews,
    hasMore,
    isLoading: first.isLoading,
    hasError: computed(() => first.error.value !== null),
    isLoadingMore: more.isLoading,
    isLoadingRecent: latest.isLoading,
    hasRecentError: computed(() => latest.error.value !== null),
    load: first.execute,
    loadMore: more.execute,
    loadRecent: latest.execute,
  };
}
