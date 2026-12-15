import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/lessons.service";
import type { LessonItemDto } from "../services/lessons.service";
import LessonsPage from "./LessonsPage.vue";

vi.mock("../services/lessons.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

const lesson = (id: string, overrides: Partial<LessonItemDto> = {}): LessonItemDto => ({
  id,
  instructorId: "i",
  title: `Clase ${id}`,
  description: "d",
  level: "BEGINNER",
  durationSeconds: 90,
  thumbnailUrl: null,
  premiumOnly: false,
  locked: false,
  status: "PUBLISHED",
  publishedAt: null,
  topics: [],
  progress: null,
  favorite: false,
  ...overrides,
});

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(LessonsPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("LessonsPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchTopics).mockResolvedValue([
      { code: "LIGHT", name: "Luz", sortOrder: 1 },
    ]);
    vi.mocked(service.fetchContinue).mockResolvedValue([]);
    vi.mocked(service.fetchCatalog).mockResolvedValue([
      lesson("a"),
      lesson("b", { locked: true, premiumOnly: true }),
    ]);
    vi.mocked(service.fetchFavorites).mockResolvedValue([lesson("f")]);
  });

  it("should list the lessons and mark the locked premium one with a padlock", async () => {
    const wrapper = await mountPage();

    expect(byId(wrapper, "lessons--page--item-a-title-txt").text()).toBe("Clase a");
    expect(byId(wrapper, "lessons--page--item-b-lock-misc").exists()).toBe(true);
    expect(byId(wrapper, "lessons--page--item-a-lock-misc").exists()).toBe(false);
  });

  it("should ask for the lessons of a topic when the topic filter changes", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "lessons--filters--topic-select").trigger("click");
    await byId(wrapper, "lessons--filters--topic-option-LIGHT-btn").trigger("click");
    await flushPromises();

    expect(service.fetchCatalog).toHaveBeenLastCalledWith(
      expect.objectContaining({ topic: "LIGHT", page: 0 }),
    );
  });

  it("should show the favourites when that tab is chosen", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "lessons--page--tabs-favorites-btn").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "lessons--page--item-f-title-txt").exists()).toBe(true);
    expect(byId(wrapper, "lessons--page--item-a-title-txt").exists()).toBe(false);
  });

  it("should show the empty state when there are no lessons", async () => {
    vi.mocked(service.fetchCatalog).mockResolvedValue([]);

    const wrapper = await mountPage();

    expect(byId(wrapper, "lessons--page--state-empty-misc").exists()).toBe(true);
  });
});
