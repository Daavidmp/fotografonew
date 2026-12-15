import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import { fetchMine, type CorrectionSummaryDto } from "../services/corrections.service";

export const PAGE_SIZE = 10;
const RECENT_SIZE = 3;

/** The corrections the signed-in person asked for: the paged list and the short "recent" strip. */
export const useCorrectionsStore = defineStore("corrections", () => {
  // ── State ──
  const items = ref<CorrectionSummaryDto[]>([]);
  const recent = ref<CorrectionSummaryDto[]>([]);
  const page = ref(0);
  const hasMore = ref(false);

  // ── Actions ──
  async function loadFirst(): Promise<void> {
    const first = await fetchMine(0, PAGE_SIZE);
    items.value = first;
    page.value = 0;
    // A full page means there may be another one; the backend returns a bare list with no total.
    hasMore.value = first.length === PAGE_SIZE;
  }

  async function loadMore(): Promise<void> {
    const next = await fetchMine(page.value + 1, PAGE_SIZE);
    items.value = [...items.value, ...next];
    page.value += 1;
    hasMore.value = next.length === PAGE_SIZE;
  }

  async function loadRecent(): Promise<void> {
    recent.value = await fetchMine(0, RECENT_SIZE);
  }

  useSessionReset(() => {
    items.value = [];
    recent.value = [];
    page.value = 0;
    hasMore.value = false;
  });

  return { items, recent, hasMore, loadFirst, loadMore, loadRecent };
});
