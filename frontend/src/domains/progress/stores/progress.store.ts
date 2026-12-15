import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  fetchProgress,
  fetchXpEntries,
  type ProgressDto,
  type XpEntryDto,
} from "../services/progress.service";

const XP_PAGE_SIZE = 20;

/** The signed-in person's progress and their XP ledger, paged with "load more". */
export const useProgressStore = defineStore("progress", () => {
  // ── State ──
  const summary = ref<ProgressDto | null>(null);
  const xpEntries = ref<XpEntryDto[]>([]);
  const xpPage = ref(0);
  /** The backend gives no total: a full page means there may be another one. */
  const hasMoreXp = ref(false);

  // ── Actions ──
  async function loadSummary(): Promise<void> {
    summary.value = await fetchProgress();
  }

  async function loadXp(): Promise<void> {
    const entries = await fetchXpEntries(0, XP_PAGE_SIZE);
    xpEntries.value = entries;
    xpPage.value = 0;
    hasMoreXp.value = entries.length === XP_PAGE_SIZE;
  }

  async function loadMoreXp(): Promise<void> {
    const next = xpPage.value + 1;
    const entries = await fetchXpEntries(next, XP_PAGE_SIZE);
    xpEntries.value = [...xpEntries.value, ...entries];
    xpPage.value = next;
    hasMoreXp.value = entries.length === XP_PAGE_SIZE;
  }

  useSessionReset(() => {
    summary.value = null;
    xpEntries.value = [];
    xpPage.value = 0;
    hasMoreXp.value = false;
  });

  return { summary, xpEntries, hasMoreXp, loadSummary, loadXp, loadMoreXp };
});
