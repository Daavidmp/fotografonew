import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/lessons.service";
import type { LessonDetailDto } from "../services/lessons.service";
import LessonDetailPage from "./LessonDetailPage.vue";

vi.mock("../services/lessons.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRoute: () => ({ params: { id: "l1" } }),
}));

const detail = (overrides: Partial<LessonDetailDto> = {}): LessonDetailDto => ({
  id: "l1",
  instructorId: "i",
  title: "La luz",
  description: "Descripción",
  level: "BEGINNER",
  durationSeconds: 120,
  thumbnailUrl: null,
  premiumOnly: false,
  locked: false,
  status: "PUBLISHED",
  publishedAt: null,
  topics: [],
  progress: null,
  favorite: false,
  videoUrl: "https://v/1.mp4",
  createdAt: "",
  updatedAt: "",
  chapters: [{ position: 1, title: "Intro", startSeconds: 0 }],
  ...overrides,
});

async function mountPage(dto: LessonDetailDto) {
  vi.mocked(service.fetchLesson).mockResolvedValue(dto);
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(LessonDetailPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("LessonDetailPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchTopics).mockResolvedValue([]);
  });

  it("should play the video and list the chapters when the lesson is unlocked", async () => {
    const wrapper = await mountPage(detail());

    expect(byId(wrapper, "lessons--player--video-misc").attributes("src")).toBe("https://v/1.mp4");
    expect(byId(wrapper, "lessons--chapters--item-1-btn").text()).toContain("Intro");
  });

  it("should show the plans link instead of the video when the lesson is locked", async () => {
    const wrapper = await mountPage(detail({ locked: true, videoUrl: null }));

    expect(byId(wrapper, "lessons--locked--panel-misc").exists()).toBe(true);
    expect(byId(wrapper, "lessons--player--video-misc").exists()).toBe(false);
    expect(byId(wrapper, "lessons--locked--plans-btn").attributes("href")).toBe("/plans");
  });

  it("should show the XP earned after marking the lesson as completed", async () => {
    vi.mocked(service.postComplete).mockResolvedValue({ positionSeconds: 120, completed: true });
    const wrapper = await mountPage(detail());

    await byId(wrapper, "lessons--detail--complete-btn").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "lessons--detail--xp-txt").text()).toBe(
      "¡Clase completada! Has ganado 100 XP.",
    );
  });

  it("should favourite the lesson when the heart is pressed", async () => {
    const wrapper = await mountPage(detail());

    await byId(wrapper, "lessons--detail--favorite-btn").trigger("click");
    await flushPromises();

    expect(service.putFavorite).toHaveBeenCalledWith("l1");
    expect(byId(wrapper, "lessons--detail--favorite-btn").text()).toBe("Quitar de guardadas");
  });
});
