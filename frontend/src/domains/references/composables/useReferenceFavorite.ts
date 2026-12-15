import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useReferencesStore } from "../stores/references.store";

export function useReferenceFavorite() {
  const store = useReferencesStore();
  const { execute, isLoading } = useAsyncState((id: string, favorite: boolean) =>
    store.setFavorite(id, favorite),
  );
  return { setFavorite: execute, isLoading };
}
