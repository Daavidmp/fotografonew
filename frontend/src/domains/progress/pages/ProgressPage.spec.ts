import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import * as service from "../services/progress.service";
import ProgressPage from "./ProgressPage.vue";

vi.mock("../services/progress.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/auth.service");

const entry = (id: number) => ({
  id,
  amount: 10,
  sourceType: "CHALLENGE",
  sourceId: null,
  createdAt: "2026-12-01T10:00:00Z",
});

describe("ProgressPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchProgress).mockResolvedValue({
      totalXp: 20,
      level: { number: 1, name: "Novato", minXp: 0, nextLevelMinXp: 100 },
      xpToNextLevel: 80,
      streakDays: 0,
      badges: [
        {
          code: "FIRST",
          name: "Primera foto",
          description: "d",
          icon: "camera",
          awardedAt: "2026-12-01T00:00:00Z",
        },
      ],
      availableBadges: [
        { code: "STREAK_7", name: "Constante", description: "d", icon: "flame", awardedAt: null },
      ],
    });
  });

  it("should show earned and pending badges and the translated XP history", async () => {
    vi.mocked(service.fetchXpEntries).mockResolvedValue([entry(1)]);
    const wrapper = mount(ProgressPage, { global: { plugins: [createPinia()] } });
    await flushPromises();

    expect(wrapper.find('[data-testid="progress--page--level-name-txt"]').text()).toBe("Novato");
    expect(wrapper.find('[data-testid="progress--badge-FIRST-name-txt"]').text()).toBe(
      "Primera foto",
    );
    expect(wrapper.find('[data-testid="progress--badge-STREAK_7-date-txt"]').exists()).toBe(false);
    expect(wrapper.find('[data-testid="progress--xp-entry-1-source-txt"]').text()).toBe("Reto");
    expect(wrapper.find('[data-testid="progress--xp-list--more-btn"]').exists()).toBe(false);
  });

  it("should load the next page of the history when asked", async () => {
    vi.mocked(service.fetchXpEntries)
      .mockResolvedValueOnce(Array.from({ length: 20 }, (_, i) => entry(i + 1)))
      .mockResolvedValueOnce([entry(21)]);
    const wrapper = mount(ProgressPage, { global: { plugins: [createPinia()] } });
    await flushPromises();

    await wrapper.find('[data-testid="progress--xp-list--more-btn"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-testid="progress--xp-entry-21-amount-txt"]').text()).toBe("+10 XP");
    expect(wrapper.find('[data-testid="progress--xp-list--more-btn"]').exists()).toBe(false);
  });
});
