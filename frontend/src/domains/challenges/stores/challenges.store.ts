import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  fetchChallenge,
  fetchChallenges,
  fetchDailyChallenge,
  fetchMySubmissions,
  postSubmission,
  type ChallengeDetailDto,
  type ChallengeSummaryDto,
  type MySubmissionDto,
  type SubmissionDto,
} from "../services/challenges.service";

export const CHALLENGES_PAGE_SIZE = 12;

export const useChallengesStore = defineStore("challenges", () => {
  // ── State ──
  const catalog = ref<ChallengeSummaryDto[]>([]);
  const catalogHasMore = ref(false);
  const mySubmissions = ref<MySubmissionDto[]>([]);
  const submissionsHasMore = ref(false);
  const daily = ref<ChallengeDetailDto | null>(null);
  const challenge = ref<ChallengeDetailDto | null>(null);

  // A slow earlier response must not overwrite the page of a newer filter.
  let catalogCall = 0;

  // ── Actions ──
  async function loadCatalog(category: string, page: number): Promise<void> {
    const call = ++catalogCall;
    const items = await fetchChallenges({
      category: category || undefined,
      page,
      size: CHALLENGES_PAGE_SIZE,
    });
    if (call !== catalogCall) return;
    catalog.value = page === 0 ? items : [...catalog.value, ...items];
    catalogHasMore.value = items.length === CHALLENGES_PAGE_SIZE;
  }

  async function loadMySubmissions(page: number): Promise<void> {
    const items = await fetchMySubmissions({ page, size: CHALLENGES_PAGE_SIZE });
    mySubmissions.value = page === 0 ? items : [...mySubmissions.value, ...items];
    submissionsHasMore.value = items.length === CHALLENGES_PAGE_SIZE;
  }

  async function loadDaily(): Promise<void> {
    daily.value = null;
    daily.value = await fetchDailyChallenge();
  }

  async function loadChallenge(id: string): Promise<void> {
    challenge.value = null;
    challenge.value = await fetchChallenge(id);
  }

  async function submit(id: string, photoId: string): Promise<SubmissionDto> {
    const submission = await postSubmission(id, photoId);
    const markSent = <T extends ChallengeSummaryDto>(item: T): T =>
      item.id === id ? { ...item, submitted: true } : item;
    catalog.value = catalog.value.map(markSent);
    if (daily.value) daily.value = markSent(daily.value);
    if (challenge.value) challenge.value = markSent(challenge.value);
    return submission;
  }

  useSessionReset(() => {
    catalog.value = [];
    mySubmissions.value = [];
    daily.value = null;
    challenge.value = null;
  });

  return {
    catalog,
    catalogHasMore,
    mySubmissions,
    submissionsHasMore,
    daily,
    challenge,
    loadCatalog,
    loadMySubmissions,
    loadDaily,
    loadChallenge,
    submit,
  };
});
