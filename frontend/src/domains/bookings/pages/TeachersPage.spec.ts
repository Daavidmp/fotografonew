import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import type { TeacherSummaryDto } from "../services/bookings.service";
import TeachersPage from "./TeachersPage.vue";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

const teacher = (overrides: Partial<TeacherSummaryDto> = {}): TeacherSummaryDto => ({
  userId: "t1",
  displayName: "Luis",
  headline: "Retratista",
  sessionPriceCents: null,
  sessionMinutes: 30,
  topics: ["LIGHT"],
  nextSlotAt: null,
  ...overrides,
});

describe("TeachersPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should list teachers and say the price is to be defined when there is none", async () => {
    vi.mocked(service.fetchTeachers).mockResolvedValue([teacher()]);
    const wrapper = mount(TeachersPage);
    await flushPromises();

    expect(wrapper.find('[data-testid="teachers--list--name-t1-txt"]').text()).toBe("Luis");
    expect(wrapper.find('[data-testid="teachers--list--price-t1-txt"]').text()).toBe(
      "Precio por definir",
    );
  });

  it("should reload with the chosen topic", async () => {
    vi.mocked(service.fetchTeachers).mockResolvedValue([]);
    const wrapper = mount(TeachersPage);
    await flushPromises();

    await wrapper.find('[data-testid="teachers--page--topic-select"]').trigger("click");
    await wrapper.find('[data-testid="teachers--page--topic-option-LIGHT-btn"]').trigger("click");
    await flushPromises();

    expect(service.fetchTeachers).toHaveBeenLastCalledWith(
      expect.objectContaining({ topic: "LIGHT", page: 0 }),
    );
  });
});
