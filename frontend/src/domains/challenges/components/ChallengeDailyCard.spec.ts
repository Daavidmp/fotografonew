import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/challenges.service";
import type { ChallengeDetailDto } from "../services/challenges.service";
import ChallengeDailyCard from "./ChallengeDailyCard.vue";

vi.mock("../services/challenges.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

async function mountCard() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(ChallengeDailyCard, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

describe("ChallengeDailyCard", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should show today's challenge with its XP and a link to it", async () => {
    vi.mocked(service.fetchDailyChallenge).mockResolvedValue({
      id: "c1",
      title: "Hora azul",
      description: "",
      category: "NIGHT",
      minLevel: 1,
      xpReward: 80,
      estimatedMinutes: null,
      thumbnailUrl: null,
      lessonId: null,
      locked: false,
      submitted: false,
      tips: [],
    } satisfies ChallengeDetailDto);

    const wrapper = await mountCard();

    expect(wrapper.find('[data-testid="challenges--daily--challenge-title-txt"]').text()).toBe(
      "Hora azul",
    );
    expect(wrapper.find('[data-testid="challenges--daily--xp-txt"]').text()).toBe("+80 XP");
    expect(wrapper.find('[data-testid="challenges--daily--card-misc"]').attributes("href")).toBe(
      "/challenges/c1",
    );
  });

  it("should show the empty message instead of an error when there is no challenge today", async () => {
    vi.mocked(service.fetchDailyChallenge).mockRejectedValue({ response: { status: 404 } });

    const wrapper = await mountCard();

    expect(wrapper.find('[data-testid="challenges--daily--empty-txt"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="challenges--daily--state-error-misc"]').exists()).toBe(
      false,
    );
  });
});
