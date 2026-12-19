import { computed, onMounted } from "vue";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { usePlansStore } from "../stores/plans.store";

/** Whether to show the ad slot: only once my plan is known and it is not ad-free (the free plan has ads). */
export function useAdBanner() {
  const store = usePlansStore();
  const { mine } = storeToRefs(store);
  const { execute } = useAsyncState(() => store.loadMine());

  onMounted(() => {
    if (!mine.value) void execute();
  });

  return { showAds: computed(() => mine.value !== null && !mine.value.adFree) };
}
