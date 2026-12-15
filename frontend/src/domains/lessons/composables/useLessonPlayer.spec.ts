import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ref } from "vue";
import { mountComposable } from "~/test-setup";
import * as service from "../services/lessons.service";
import { PROGRESS_SAVE_INTERVAL_MS, useLessonPlayer } from "./useLessonPlayer";

vi.mock("../services/lessons.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

function fakeVideo(currentTime: number) {
  return { currentTime, play: vi.fn(() => Promise.resolve()) } as unknown as HTMLVideoElement;
}

describe("useLessonPlayer", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();
    vi.mocked(service.putProgress).mockResolvedValue({ positionSeconds: 0, completed: false });
  });

  afterEach(() => vi.useRealTimers());

  function setup(video: HTMLVideoElement, resumeAt = 0) {
    return mountComposable(() =>
      useLessonPlayer(
        ref(video),
        () => "l1",
        () => resumeAt,
      ),
    );
  }

  it("should save the position every 15 seconds while playing", async () => {
    const video = fakeVideo(10);
    const { result } = setup(video);

    result.onPlay();
    await vi.advanceTimersByTimeAsync(PROGRESS_SAVE_INTERVAL_MS);
    video.currentTime = 25;
    await vi.advanceTimersByTimeAsync(PROGRESS_SAVE_INTERVAL_MS);

    expect(service.putProgress).toHaveBeenNthCalledWith(1, "l1", 10);
    expect(service.putProgress).toHaveBeenNthCalledWith(2, "l1", 25);
  });

  it("should save once on pause and stop the periodic saving", async () => {
    const { result } = setup(fakeVideo(7));

    result.onPlay();
    result.onPause();
    await vi.advanceTimersByTimeAsync(PROGRESS_SAVE_INTERVAL_MS * 3);

    expect(service.putProgress).toHaveBeenCalledTimes(1);
    expect(service.putProgress).toHaveBeenCalledWith("l1", 7);
  });

  it("should resume from the saved position once the metadata is loaded", () => {
    const video = fakeVideo(0);
    const { result } = setup(video, 120);

    result.onLoadedMetadata();

    expect(video.currentTime).toBe(120);
  });

  it("should jump to a chapter and play", () => {
    const video = fakeVideo(0);
    const { result } = setup(video);

    result.seek(300);

    expect(video.currentTime).toBe(300);
    expect(video.play).toHaveBeenCalled();
  });

  it("should save the last position when the screen closes", () => {
    const { unmount } = setup(fakeVideo(33));

    unmount();

    expect(service.putProgress).toHaveBeenCalledWith("l1", 33);
  });
});
