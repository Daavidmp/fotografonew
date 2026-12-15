// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/corrections.service";
import { useCorrectionQueueStore } from "./correctionQueue.store";
import { PAGE_SIZE, useCorrectionsStore } from "./corrections.store";

vi.mock("../services/corrections.service");
vi.mock("~/shared/services/auth.service");

const summary = (id: string) => ({
  id,
  photoId: "p",
  status: "REQUESTED" as const,
  topics: [],
  marks: 0,
  suggestions: 0,
  requestedAt: "",
  acceptedAt: null,
  completedAt: null,
});
const fullPage = () => Array.from({ length: PAGE_SIZE }, (_, i) => summary(`c${i}`));

describe("corrections stores", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should append the next page and stop offering more when a short page arrives", async () => {
    vi.mocked(service.fetchMine)
      .mockResolvedValueOnce(fullPage())
      .mockResolvedValueOnce([summary("last")]);
    const store = useCorrectionsStore();

    await store.loadFirst();
    expect(store.hasMore).toBe(true);
    await store.loadMore();

    expect(service.fetchMine).toHaveBeenLastCalledWith(1, PAGE_SIZE);
    expect(store.items).toHaveLength(PAGE_SIZE + 1);
    expect(store.hasMore).toBe(false);
  });

  it("should keep the three latest apart from the paged list", async () => {
    vi.mocked(service.fetchMine).mockResolvedValue([summary("a")]);
    const store = useCorrectionsStore();

    await store.loadRecent();

    expect(service.fetchMine).toHaveBeenCalledWith(0, 3);
    expect(store.recent.map((c) => c.id)).toEqual(["a"]);
    expect(store.items).toEqual([]);
  });

  it("should drop a taken request from the queue", async () => {
    vi.mocked(service.fetchQueue).mockResolvedValue([summary("a"), summary("b")]);
    vi.mocked(service.acceptCorrection).mockResolvedValue({} as service.CorrectionDto);
    const store = useCorrectionQueueStore();
    await store.loadFirst();

    await store.accept("a");

    expect(service.acceptCorrection).toHaveBeenCalledWith("a");
    expect(store.items.map((c) => c.id)).toEqual(["b"]);
  });
});
