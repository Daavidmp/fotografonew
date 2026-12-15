import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/challenges.service";
import type { ChallengeSummaryDto } from "../services/challenges.service";
import ChallengesPage from "./ChallengesPage.vue";

vi.mock("../services/challenges.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

const challenge = (
  id: string,
  overrides: Partial<ChallengeSummaryDto> = {},
): ChallengeSummaryDto => ({
  id,
  title: `Reto ${id}`,
  description: "d",
  category: "STREET",
  minLevel: 1,
  xpReward: 50,
  estimatedMinutes: null,
  thumbnailUrl: null,
  lessonId: null,
  locked: false,
  submitted: false,
  ...overrides,
});

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(ChallengesPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("ChallengesPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchDailyChallenge).mockRejectedValue({ response: { status: 404 } });
    vi.mocked(service.fetchChallenges).mockResolvedValue([
      challenge("a", { submitted: true }),
      challenge("b", { locked: true, minLevel: 4 }),
    ]);
    vi.mocked(service.fetchMySubmissions).mockResolvedValue([
      {
        id: "s1",
        challengeId: "a",
        challengeTitle: "Reto a",
        photoId: "p",
        photoUrl: "https://img/1",
        photoUrlExpiresAt: null,
        status: "SUBMITTED",
        xpAwarded: 50,
        submittedAt: "2026-12-01T10:00:00Z",
      },
    ]);
  });

  it("should mark the submitted challenge and show the level required by the locked one", async () => {
    const wrapper = await mountPage();

    expect(byId(wrapper, "challenges--page--item-a-submitted-txt").exists()).toBe(true);
    expect(byId(wrapper, "challenges--page--item-b-locked-txt").text()).toBe("Requiere nivel 4");
  });

  it("should filter by category through the backend", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "challenges--page--category-select").trigger("click");
    await byId(wrapper, "challenges--page--category-option-NIGHT-btn").trigger("click");
    await flushPromises();

    expect(service.fetchChallenges).toHaveBeenLastCalledWith({
      category: "NIGHT",
      page: 0,
      size: 12,
    });
  });

  it("should list my submissions in their tab", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "challenges--page--tabs-mine-btn").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "challenges--page--submission-s1-title-txt").text()).toBe("Reto a");
    expect(byId(wrapper, "challenges--page--submission-s1-photo-misc").attributes("src")).toBe(
      "https://img/1",
    );
  });
});
