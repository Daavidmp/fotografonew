// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import { fetchProgress, fetchXpEntries, PROGRESS_URLS } from "./progress.service";

vi.mock("~/shared/services/httpClient", () => ({ apiService: { get: vi.fn() } }));

describe("progress.service", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should read my progress from its endpoint and return the raw body", async () => {
    vi.mocked(apiService.get).mockResolvedValue({ data: { totalXp: 5 } } as never);

    expect(await fetchProgress()).toEqual({ totalXp: 5 });
    expect(apiService.get).toHaveBeenCalledWith(PROGRESS_URLS.me, { signal: undefined });
  });

  it("should ask the XP ledger for the given page and size", async () => {
    vi.mocked(apiService.get).mockResolvedValue({ data: [] } as never);

    await fetchXpEntries(2, 20);

    expect(apiService.get).toHaveBeenCalledWith(PROGRESS_URLS.xp, {
      params: { page: 2, size: 20 },
      signal: undefined,
    });
  });
});
