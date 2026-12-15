// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  deleteReferenceFavorite,
  fetchReferences,
  postAttempt,
  putReferenceFavorite,
  REFERENCES_URLS,
} from "./references.service";

vi.mock("~/shared/services/httpClient", () => ({
  apiService: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}));

describe("references service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: [] } as never);
    vi.mocked(apiService.post).mockResolvedValue({ data: {} } as never);
  });

  it("should send kind, difficulty and page as query params", async () => {
    await fetchReferences({ kind: "FILM", difficulty: "BEGINNER", page: 0, size: 12 });

    expect(apiService.get).toHaveBeenCalledWith(REFERENCES_URLS.collection, {
      params: { kind: "FILM", difficulty: "BEGINNER", page: 0, size: 12 },
    });
  });

  it("should use PUT to favourite and DELETE to unfavourite", async () => {
    await putReferenceFavorite("r1");
    await deleteReferenceFavorite("r1");

    expect(apiService.put).toHaveBeenCalledWith("/api/references/r1/favorite");
    expect(apiService.delete).toHaveBeenCalledWith("/api/references/r1/favorite");
  });

  it("should post the photo id and show the errors inline when sending an attempt", async () => {
    await postAttempt("r1", "p1");

    expect(apiService.post).toHaveBeenCalledWith(
      "/api/references/r1/attempts",
      { photoId: "p1" },
      { skipFeedbackInterceptor: true },
    );
  });
});
