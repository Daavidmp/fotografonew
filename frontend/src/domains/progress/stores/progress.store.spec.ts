// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/progress.service";
import { useProgressStore } from "./progress.store";

vi.mock("../services/progress.service");
vi.mock("~/shared/services/auth.service");

const entries = (from: number, count: number) =>
  Array.from({ length: count }, (_, i) => ({
    id: from + i,
    amount: 1,
    sourceType: "LESSON",
    sourceId: null,
    createdAt: "",
  }));

describe("progress store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should keep the summary the backend returned", async () => {
    vi.mocked(service.fetchProgress).mockResolvedValue({ totalXp: 1 } as service.ProgressDto);
    const store = useProgressStore();

    await store.loadSummary();

    expect(store.summary).toEqual({ totalXp: 1 });
  });

  it("should offer more only while a full page comes back, and append the next page", async () => {
    vi.mocked(service.fetchXpEntries)
      .mockResolvedValueOnce(entries(1, 20))
      .mockResolvedValueOnce(entries(21, 3));
    const store = useProgressStore();

    await store.loadXp();
    expect(store.hasMoreXp).toBe(true);

    await store.loadMoreXp();

    expect(service.fetchXpEntries).toHaveBeenLastCalledWith(1, 20);
    expect(store.xpEntries).toHaveLength(23);
    expect(store.hasMoreXp).toBe(false);
  });
});
