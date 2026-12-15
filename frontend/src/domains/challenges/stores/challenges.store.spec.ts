// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/challenges.service";
import type { ChallengeDetailDto, ChallengeSummaryDto } from "../services/challenges.service";
import { CHALLENGES_PAGE_SIZE, useChallengesStore } from "./challenges.store";

vi.mock("../services/challenges.service");
vi.mock("~/shared/services/auth.service");

const summary = (id: string) => ({ id, submitted: false }) as ChallengeSummaryDto;

describe("challenges store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should append the next page and know when there are no more", async () => {
    const full = Array.from({ length: CHALLENGES_PAGE_SIZE }, (_, i) => summary(`a${i}`));
    vi.mocked(service.fetchChallenges)
      .mockResolvedValueOnce(full)
      .mockResolvedValueOnce([summary("z")]);
    const store = useChallengesStore();

    await store.loadCatalog("", 0);
    expect(store.catalogHasMore).toBe(true);
    await store.loadCatalog("", 1);

    expect(store.catalog).toHaveLength(CHALLENGES_PAGE_SIZE + 1);
    expect(store.catalogHasMore).toBe(false);
    expect(service.fetchChallenges).toHaveBeenCalledWith({
      category: undefined,
      page: 0,
      size: CHALLENGES_PAGE_SIZE,
    });
  });

  it("should mark the challenge as submitted in the catalogue and the open detail after submitting", async () => {
    vi.mocked(service.fetchChallenges).mockResolvedValue([summary("c1"), summary("c2")]);
    vi.mocked(service.fetchChallenge).mockResolvedValue({
      id: "c1",
      submitted: false,
      tips: [],
    } as unknown as ChallengeDetailDto);
    vi.mocked(service.postSubmission).mockResolvedValue({ xpAwarded: 150 } as never);
    const store = useChallengesStore();
    await store.loadCatalog("", 0);
    await store.loadChallenge("c1");

    const submission = await store.submit("c1", "p1");

    expect(submission.xpAwarded).toBe(150);
    expect(store.catalog.map((item) => item.submitted)).toEqual([true, false]);
    expect(store.challenge?.submitted).toBe(true);
  });
});
