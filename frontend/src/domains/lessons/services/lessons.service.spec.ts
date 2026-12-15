// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  LESSONS_URLS,
  deleteFavorite,
  fetchCatalog,
  putFavorite,
  putProgress,
} from "./lessons.service";

vi.mock("~/shared/services/httpClient", () => ({
  apiService: { get: vi.fn(), put: vi.fn(), post: vi.fn(), delete: vi.fn() },
}));

describe("lessons service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: [] } as never);
    vi.mocked(apiService.put).mockResolvedValue({
      data: { positionSeconds: 5, completed: false },
    } as never);
    vi.mocked(apiService.delete).mockResolvedValue({ data: undefined } as never);
  });

  it("should send the filters and the page as query params when fetching the catalogue", async () => {
    await fetchCatalog({ topic: "LIGHT", q: "sol", page: 1, size: 12 });

    expect(apiService.get).toHaveBeenCalledWith(LESSONS_URLS.catalog, {
      params: { topic: "LIGHT", q: "sol", page: 1, size: 12 },
    });
  });

  it("should save the position without the error toast when reporting progress", async () => {
    await putProgress("l1", 42);

    expect(apiService.put).toHaveBeenCalledWith(
      "/api/lessons/l1/progress",
      { positionSeconds: 42 },
      { skipFeedbackInterceptor: true },
    );
  });

  it("should use PUT to favourite and DELETE to unfavourite", async () => {
    await putFavorite("l1");
    await deleteFavorite("l1");

    expect(apiService.put).toHaveBeenCalledWith("/api/lessons/l1/favorite");
    expect(apiService.delete).toHaveBeenCalledWith("/api/lessons/l1/favorite");
  });
});
