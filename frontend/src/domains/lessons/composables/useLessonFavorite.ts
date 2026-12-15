import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";

export function useLessonFavorite() {
  const store = useLessonsStore();
  const { execute, isLoading } = useAsyncState((id: string, favorite: boolean) =>
    store.setFavorite(id, favorite),
  );
  return { setFavorite: execute, isLoading };
}
