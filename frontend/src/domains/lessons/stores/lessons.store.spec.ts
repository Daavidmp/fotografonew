// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/lessons.service";
import type { LessonDetailDto, LessonItemDto } from "../services/lessons.service";
import { LESSONS_PAGE_SIZE, useLessonsStore } from "./lessons.store";

vi.mock("../services/lessons.service");
vi.mock("~/shared/services/auth.service");

const lesson = (id: string, favorite = false) => ({ id, favorite }) as LessonItemDto;
const filters = { topic: "", level: "", q: "  " };

describe("lessons store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should replace the catalogue on page 0 and append on the next, dropping empty filters", async () => {
    const full = Array.from({ length: LESSONS_PAGE_SIZE }, (_, i) => lesson(`a${i}`));
    vi.mocked(service.fetchCatalog)
      .mockResolvedValueOnce(full)
      .mockResolvedValueOnce([lesson("b")]);
    const store = useLessonsStore();

    await store.loadCatalog(filters, 0);
    expect(store.catalogHasMore).toBe(true);
    await store.loadCatalog(filters, 1);

    expect(store.catalog).toHaveLength(LESSONS_PAGE_SIZE + 1);
    expect(store.catalogHasMore).toBe(false);
    expect(service.fetchCatalog).toHaveBeenCalledWith({
      topic: undefined,
      level: undefined,
      q: undefined,
      page: 0,
      size: LESSONS_PAGE_SIZE,
    });
  });

  it("should ignore a slow response that a newer one has overtaken", async () => {
    let releaseOld!: (items: LessonItemDto[]) => void;
    vi.mocked(service.fetchCatalog)
      .mockReturnValueOnce(new Promise((resolve) => (releaseOld = resolve)))
      .mockResolvedValueOnce([lesson("new")]);
    const store = useLessonsStore();

    const old = store.loadCatalog(filters, 0);
    await store.loadCatalog(filters, 0);
    releaseOld([lesson("old")]);
    await old;

    expect(store.catalog.map((item) => item.id)).toEqual(["new"]);
  });

  it("should flip the favourite everywhere and drop it from the favourites list when removed", async () => {
    vi.mocked(service.fetchCatalog).mockResolvedValue([lesson("l1", true)]);
    vi.mocked(service.fetchFavorites).mockResolvedValue([lesson("l1", true)]);
    const store = useLessonsStore();
    await store.loadCatalog(filters, 0);
    await store.loadFavorites(0);

    await store.setFavorite("l1", false);

    expect(service.deleteFavorite).toHaveBeenCalledWith("l1");
    expect(store.catalog[0]?.favorite).toBe(false);
    expect(store.favorites).toEqual([]);
  });

  it("should store the returned progress on the open lesson when completing it", async () => {
    vi.mocked(service.fetchLesson).mockResolvedValue({
      id: "l1",
      progress: null,
    } as LessonDetailDto);
    vi.mocked(service.postComplete).mockResolvedValue({ positionSeconds: 9, completed: true });
    const store = useLessonsStore();
    await store.loadLesson("l1");

    await store.complete("l1");

    expect(store.lesson?.progress).toEqual({ positionSeconds: 9, completed: true });
  });
});
