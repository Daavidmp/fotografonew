import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/corrections.service";
import CorrectionRecentList from "../components/CorrectionRecentList.vue";
import CorrectionsPage from "./CorrectionsPage.vue";

vi.mock("../services/corrections.service", async (original) => ({
  ...(await original<typeof service>()),
  fetchMine: vi.fn(),
}));
vi.mock("~/domains/photos", () => ({
  PhotoImage: { template: "<i />" },
  PhotoPicker: { template: "<i />" },
}));
vi.mock("~/shared/services/auth.service");

const summary = (id: string) => ({
  id,
  photoId: "p",
  status: "COMPLETED" as const,
  topics: [],
  marks: 0,
  suggestions: 1,
  requestedAt: "2026-12-01T10:00:00Z",
  acceptedAt: null,
  completedAt: null,
});

async function mountComponent(component: typeof CorrectionsPage | typeof CorrectionRecentList) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(component, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

describe("CorrectionsPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should list my corrections as links to their detail, with status and no-topic fallback", async () => {
    vi.mocked(service.fetchMine).mockResolvedValue([summary("a")]);

    const wrapper = await mountComponent(CorrectionsPage);

    expect(wrapper.find('[data-testid="corrections--page--item-a-misc"]').attributes("href")).toBe(
      "/corrections/a",
    );
    expect(wrapper.find('[data-testid="corrections--page--item-a-status-txt"]').text()).toBe(
      "Completada",
    );
    expect(wrapper.find('[data-testid="corrections--page--item-a-topics-txt"]').text()).toBe(
      "Sin tema concreto",
    );
    expect(wrapper.find('[data-testid="corrections--page--more-btn"]').exists()).toBe(false);
  });

  it("should load the next page when asked for more", async () => {
    const page = Array.from({ length: 10 }, (_, i) => summary(`c${i}`));
    vi.mocked(service.fetchMine)
      .mockResolvedValueOnce(page)
      .mockResolvedValueOnce([summary("last")]);
    const wrapper = await mountComponent(CorrectionsPage);

    await wrapper.find('[data-testid="corrections--page--more-btn"]').trigger("click");
    await flushPromises();

    expect(service.fetchMine).toHaveBeenLastCalledWith(1, 10);
    expect(wrapper.find('[data-testid="corrections--page--item-last-misc"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="corrections--page--more-btn"]').exists()).toBe(false);
  });

  it("should offer to ask for the first correction when there are none", async () => {
    vi.mocked(service.fetchMine).mockResolvedValue([]);

    const wrapper = await mountComponent(CorrectionsPage);

    expect(wrapper.find('[data-testid="corrections--page--state-empty-title-txt"]').text()).toBe(
      "Todavía no tienes correcciones",
    );
    expect(wrapper.find('[data-testid="corrections--page--new-btn"]').attributes("href")).toBe(
      "/corrections/new",
    );
  });
});

describe("CorrectionRecentList", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should load itself with the three latest and link each to its detail", async () => {
    vi.mocked(service.fetchMine).mockResolvedValue([summary("a"), summary("b")]);

    const wrapper = await mountComponent(CorrectionRecentList);

    expect(service.fetchMine).toHaveBeenCalledWith(0, 3);
    expect(
      wrapper.find('[data-testid="corrections--recent--item-b-misc"]').attributes("href"),
    ).toBe("/corrections/b");
  });

  it("should link to the request form when there is nothing yet", async () => {
    vi.mocked(service.fetchMine).mockResolvedValue([]);

    const wrapper = await mountComponent(CorrectionRecentList);

    expect(wrapper.find('[data-testid="corrections--recent--new-btn"]').attributes("href")).toBe(
      "/corrections/new",
    );
  });
});
