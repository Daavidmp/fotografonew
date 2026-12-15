// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as photosService from "../services/photos.service";
import { usePhotoUrlsStore } from "./photoUrls.store";

vi.mock("../services/photos.service");
vi.mock("~/shared/services/auth.service");

const NOW = new Date("2026-12-15T10:00:00Z");
const photo = (url: string, expiresInMs: number) => ({
  id: "p1",
  contentType: "image/png",
  sizeBytes: 1,
  width: 1,
  height: 1,
  createdAt: "",
  url,
  urlExpiresAt: new Date(NOW.getTime() + expiresInMs).toISOString(),
});

describe("photoUrls store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();
    vi.setSystemTime(NOW);
    setActivePinia(createPinia());
  });

  afterEach(() => vi.useRealTimers());

  it("should reuse a link that is still valid instead of asking the backend again", async () => {
    vi.mocked(photosService.fetchPhoto).mockResolvedValue(photo("https://files/1", 10 * 60_000));
    const store = usePhotoUrlsStore();

    expect(await store.ensureUrl("p1")).toBe("https://files/1");
    expect(await store.ensureUrl("p1")).toBe("https://files/1");

    expect(photosService.fetchPhoto).toHaveBeenCalledOnce();
  });

  it("should ask again once the link is about to expire, a minute early so an image never loads a dead URL", async () => {
    vi.mocked(photosService.fetchPhoto)
      .mockResolvedValueOnce(photo("https://files/old", 10 * 60_000))
      .mockResolvedValueOnce(photo("https://files/new", 10 * 60_000));
    const store = usePhotoUrlsStore();
    await store.ensureUrl("p1");

    vi.setSystemTime(new Date(NOW.getTime() + 9.5 * 60_000));

    expect(await store.ensureUrl("p1")).toBe("https://files/new");
  });
});
