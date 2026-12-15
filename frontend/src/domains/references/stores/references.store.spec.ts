// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/references.service";
import type { ReferenceDetailDto, ReferenceSummaryDto } from "../services/references.service";
import { REFERENCES_PAGE_SIZE, useReferencesStore } from "./references.store";

vi.mock("../services/references.service");
vi.mock("~/shared/services/auth.service");

const summary = (id: string, favorite = false) => ({ id, favorite }) as ReferenceSummaryDto;
const filters = { kind: "", difficulty: "" };

describe("references store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should append the next page and drop empty filters from the request", async () => {
    const full = Array.from({ length: REFERENCES_PAGE_SIZE }, (_, i) => summary(`a${i}`));
    vi.mocked(service.fetchReferences)
      .mockResolvedValueOnce(full)
      .mockResolvedValueOnce([summary("z")]);
    const store = useReferencesStore();

    await store.loadCatalog(filters, 0);
    expect(store.catalogHasMore).toBe(true);
    await store.loadCatalog(filters, 1);

    expect(store.catalog).toHaveLength(REFERENCES_PAGE_SIZE + 1);
    expect(store.catalogHasMore).toBe(false);
    expect(service.fetchReferences).toHaveBeenCalledWith({
      kind: undefined,
      difficulty: undefined,
      page: 0,
      size: REFERENCES_PAGE_SIZE,
    });
  });

  it("should flip the favourite on the open reference and drop it from the favourites when removed", async () => {
    vi.mocked(service.fetchReference).mockResolvedValue({
      id: "r1",
      favorite: true,
      guides: [],
    } as unknown as ReferenceDetailDto);
    vi.mocked(service.fetchFavoriteReferences).mockResolvedValue([summary("r1", true)]);
    const store = useReferencesStore();
    await store.loadReference("r1");
    await store.loadFavorites(0);

    await store.setFavorite("r1", false);

    expect(service.deleteReferenceFavorite).toHaveBeenCalledWith("r1");
    expect(store.reference?.favorite).toBe(false);
    expect(store.favorites).toEqual([]);
  });

  it("should ask for the largest page of my attempts", async () => {
    vi.mocked(service.fetchMyAttempts).mockResolvedValue([]);
    const store = useReferencesStore();

    await store.loadMyAttempts();

    expect(service.fetchMyAttempts).toHaveBeenCalledWith({ page: 0, size: 100 });
  });
});
