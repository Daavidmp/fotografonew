import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  acceptCorrection,
  fetchQueue,
  type CorrectionSummaryDto,
} from "../services/corrections.service";
import { PAGE_SIZE } from "./corrections.store";

/** Requests nobody has taken yet, oldest first, for correctors. */
export const useCorrectionQueueStore = defineStore("correctionQueue", () => {
  // ── State ──
  const items = ref<CorrectionSummaryDto[]>([]);
  const page = ref(0);
  const hasMore = ref(false);

  // ── Actions ──
  async function loadFirst(): Promise<void> {
    const first = await fetchQueue(0, PAGE_SIZE);
    items.value = first;
    page.value = 0;
    hasMore.value = first.length === PAGE_SIZE;
  }

  async function loadMore(): Promise<void> {
    const next = await fetchQueue(page.value + 1, PAGE_SIZE);
    items.value = [...items.value, ...next];
    page.value += 1;
    hasMore.value = next.length === PAGE_SIZE;
  }

  /** Takes a request; it leaves the queue because it is no longer free. */
  async function accept(id: string): Promise<void> {
    await acceptCorrection(id);
    items.value = items.value.filter((item) => item.id !== id);
  }

  useSessionReset(() => {
    items.value = [];
    page.value = 0;
    hasMore.value = false;
  });

  return { items, hasMore, loadFirst, loadMore, accept };
});
