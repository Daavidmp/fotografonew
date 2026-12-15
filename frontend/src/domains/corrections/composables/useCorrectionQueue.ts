import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { push } from "~/shared/infrastructure/navigation";
import { errorStatus } from "~/shared/transformers/apiError.transformer";
import { useCorrectionQueueStore } from "../stores/correctionQueue.store";
import { toCorrectionSummaryView } from "../transformers/corrections.transformer";

const HTTP_CONFLICT = 409;

/** The queue of free requests: load, load more and take one (a lost race refreshes the list with a notice). */
export function useCorrectionQueue() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useCorrectionQueueStore();
  const { items, hasMore } = storeToRefs(store);

  const views = computed(() =>
    items.value.map((dto) => toCorrectionSummaryView(dto, { t, te, d })),
  );
  const tookTooLate = ref(false);
  const acceptingId = ref<string | null>(null);

  const first = useAsyncState(() => store.loadFirst());
  const more = useAsyncState(() => store.loadMore());

  const taking = useAsyncState(async (id: string) => {
    acceptingId.value = id;
    try {
      await store.accept(id);
    } finally {
      acceptingId.value = null;
    }
    await push(`/corrections/${id}`);
  });

  async function load(): Promise<void> {
    tookTooLate.value = false;
    await first.execute();
  }

  async function accept(id: string): Promise<void> {
    tookTooLate.value = false;
    await taking.execute(id);
    if (errorStatus(taking.error.value) === HTTP_CONFLICT) {
      tookTooLate.value = true;
      await first.execute();
    }
  }

  return {
    views,
    hasMore,
    tookTooLate,
    acceptingId,
    isLoading: first.isLoading,
    hasError: computed(() => first.error.value !== null),
    isLoadingMore: more.isLoading,
    load,
    loadMore: more.execute,
    accept,
  };
}
