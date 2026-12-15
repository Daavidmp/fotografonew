import { onBeforeUnmount, type Ref } from "vue";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";

export const PROGRESS_SAVE_INTERVAL_MS = 15_000;

/**
 * Drives a `<video>`: resumes where the person left, saves the position every ~15 s while playing and when it
 * pauses, ends or the screen closes, and jumps to a chapter. A failed save is silent: the next tick tries again.
 */
export function useLessonPlayer(
  video: Ref<HTMLVideoElement | null>,
  lessonId: () => string,
  resumeAt: () => number,
) {
  const store = useLessonsStore();
  const save = useAsyncState((seconds: number) => store.saveProgress(lessonId(), seconds));

  let timer: ReturnType<typeof setInterval> | undefined;
  let lastSaved = -1;

  function flush(): void {
    const seconds = Math.floor(video.value?.currentTime ?? 0);
    if (seconds === lastSaved) return;
    lastSaved = seconds;
    void save.execute(seconds);
  }

  function stopTimer(): void {
    clearInterval(timer);
    timer = undefined;
  }

  function onLoadedMetadata(): void {
    if (video.value && resumeAt() > 0) video.value.currentTime = resumeAt();
  }

  function onPlay(): void {
    stopTimer();
    timer = setInterval(flush, PROGRESS_SAVE_INTERVAL_MS);
  }

  function onPause(): void {
    stopTimer();
    flush();
  }

  function seek(seconds: number): void {
    if (!video.value) return;
    video.value.currentTime = seconds;
    // Autoplay can be refused by the browser; the person can still press play.
    void video.value.play().catch(() => undefined);
  }

  onBeforeUnmount(() => {
    stopTimer();
    flush();
  });

  return { onLoadedMetadata, onPlay, onPause, seek };
}
