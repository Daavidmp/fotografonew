import { computed, ref } from "vue";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";
import { LESSON_COMPLETE_XP } from "../transformers/lessons.transformer";

/** Marks the lesson as completed and reports the XP just earned (none if it was already completed). */
export function useLessonComplete() {
  const store = useLessonsStore();
  const earnedXp = ref<number | null>(null);

  const { execute, isLoading, error } = useAsyncState(async (id: string) => {
    const wasCompleted = store.lesson?.progress?.completed ?? false;
    await store.complete(id);
    earnedXp.value = wasCompleted ? 0 : LESSON_COMPLETE_XP;
  });

  return { complete: execute, isLoading, earnedXp, hasError: computed(() => error.value !== null) };
}
