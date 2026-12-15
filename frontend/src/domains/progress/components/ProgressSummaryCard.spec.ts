import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import * as service from "../services/progress.service";
import ProgressSummaryCard from "./ProgressSummaryCard.vue";

vi.mock("../services/progress.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/auth.service");

describe("ProgressSummaryCard", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should load my progress by itself and show level, streak and what is left", async () => {
    vi.mocked(service.fetchProgress).mockResolvedValue({
      totalXp: 150,
      level: { number: 2, name: "Aprendiz", minXp: 100, nextLevelMinXp: 300 },
      xpToNextLevel: 150,
      streakDays: 1,
      badges: [],
      availableBadges: [],
    });
    const wrapper = mount(ProgressSummaryCard, { global: { plugins: [createPinia()] } });
    await flushPromises();

    expect(wrapper.find('[data-testid="progress--summary-card--level-txt"]').text()).toBe(
      "Nivel 2",
    );
    expect(wrapper.find('[data-testid="progress--summary-card--name-txt"]').text()).toBe(
      "Aprendiz",
    );
    expect(wrapper.find('[data-testid="progress--summary-card--streak-txt"]').text()).toBe(
      "1 día seguido",
    );
    expect(wrapper.find('[data-testid="progress--summary-card--next-txt"]').text()).toContain(
      "150 XP",
    );
    expect(
      wrapper.find('[data-testid="progress--summary-card--bar-misc"]').attributes("aria-valuenow"),
    ).toBe("50");
  });
});
