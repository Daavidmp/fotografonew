// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  acceptCorrection,
  cancelCorrection,
  CORRECTIONS_URLS,
  completeCorrection,
  fetchMine,
  fetchQueue,
  requestCorrection,
} from "./corrections.service";

vi.mock("~/shared/services/httpClient", () => ({
  apiService: { get: vi.fn(), post: vi.fn() },
}));

type Config = { skipFeedbackInterceptor: (error: { response?: { status: number } }) => boolean };

describe("corrections.service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: [] } as never);
    vi.mocked(apiService.post).mockResolvedValue({ data: { id: "c1" } } as never);
  });

  it("should page my corrections and the queue through the query string", async () => {
    await fetchMine(2, 10);
    await fetchQueue(0, 5);

    expect(apiService.get).toHaveBeenNthCalledWith(1, CORRECTIONS_URLS.mine, {
      params: { page: 2, size: 10 },
    });
    expect(apiService.get).toHaveBeenNthCalledWith(2, CORRECTIONS_URLS.queue, {
      params: { page: 0, size: 5 },
    });
  });

  it("should let only a 402 skip the toast when requesting, so the quota is explained inline", async () => {
    await requestCorrection({ photoId: "p1", topics: [], marks: [] });

    const config = vi.mocked(apiService.post).mock.calls[0]![2] as unknown as Config;
    expect(config.skipFeedbackInterceptor({ response: { status: 402 } })).toBe(true);
    expect(config.skipFeedbackInterceptor({ response: { status: 500 } })).toBe(false);
  });

  it("should let only a 409 skip the toast when accepting, so the queue refreshes itself", async () => {
    await acceptCorrection("c1");

    expect(vi.mocked(apiService.post).mock.calls[0]![0]).toBe("/api/corrections/c1/accept");
    const config = vi.mocked(apiService.post).mock.calls[0]![2] as unknown as Config;
    expect(config.skipFeedbackInterceptor({ response: { status: 409 } })).toBe(true);
    expect(config.skipFeedbackInterceptor({ response: { status: 403 } })).toBe(false);
  });

  it("should post the delivery and the cancellation to their own endpoints", async () => {
    await completeCorrection("c1", { suggestions: [{ title: "A" }] });
    await cancelCorrection("c1");

    expect(apiService.post).toHaveBeenNthCalledWith(1, "/api/corrections/c1/complete", {
      suggestions: [{ title: "A" }],
    });
    expect(apiService.post).toHaveBeenNthCalledWith(2, "/api/corrections/c1/cancel");
  });
});
