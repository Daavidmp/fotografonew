// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  CHALLENGES_URLS,
  fetchChallenges,
  fetchDailyChallenge,
  postSubmission,
} from "./challenges.service";

vi.mock("~/shared/services/httpClient", () => ({ apiService: { get: vi.fn(), post: vi.fn() } }));

describe("challenges service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: [] } as never);
    vi.mocked(apiService.post).mockResolvedValue({ data: {} } as never);
  });

  it("should send the category and the page as query params", async () => {
    await fetchChallenges({ category: "NIGHT", page: 2, size: 12 });

    expect(apiService.get).toHaveBeenCalledWith(CHALLENGES_URLS.collection, {
      params: { category: "NIGHT", page: 2, size: 12 },
    });
  });

  it("should not toast when there is no daily challenge", async () => {
    await fetchDailyChallenge();

    expect(apiService.get).toHaveBeenCalledWith("/api/challenges/daily", {
      skipFeedbackInterceptor: true,
    });
  });

  it("should post the photo id and show the errors inline when submitting", async () => {
    await postSubmission("c1", "p1");

    expect(apiService.post).toHaveBeenCalledWith(
      "/api/challenges/c1/submissions",
      { photoId: "p1" },
      { skipFeedbackInterceptor: true },
    );
  });
});
