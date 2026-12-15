import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  deleteReferenceFavorite,
  fetchFavoriteReferences,
  fetchMyAttempts,
  fetchReference,
  fetchReferences,
  postAttempt,
  putReferenceFavorite,
  type AttemptDto,
  type MyAttemptDto,
  type ReferenceDetailDto,
  type ReferenceSummaryDto,
} from "../services/references.service";

export const REFERENCES_PAGE_SIZE = 12;
/** The backend's maximum page: attempts are filtered per reference on the client, so ask for as many as allowed. */
const ATTEMPTS_PAGE_SIZE = 100;

export interface ReferenceFilters {
  kind: string;
  difficulty: string;
}

export const useReferencesStore = defineStore("references", () => {
  // ── State ──
  const catalog = ref<ReferenceSummaryDto[]>([]);
  const catalogHasMore = ref(false);
  const favorites = ref<ReferenceSummaryDto[]>([]);
  const favoritesHasMore = ref(false);
  const reference = ref<ReferenceDetailDto | null>(null);
  const myAttempts = ref<MyAttemptDto[]>([]);

  // A slow earlier response must not overwrite the page of a newer filter.
  let catalogCall = 0;
  let favoritesCall = 0;

  // ── Actions ──
  async function loadCatalog(filters: ReferenceFilters, page: number): Promise<void> {
    const call = ++catalogCall;
    const items = await fetchReferences({
      kind: filters.kind || undefined,
      difficulty: filters.difficulty || undefined,
      page,
      size: REFERENCES_PAGE_SIZE,
    });
    if (call !== catalogCall) return;
    catalog.value = page === 0 ? items : [...catalog.value, ...items];
    catalogHasMore.value = items.length === REFERENCES_PAGE_SIZE;
  }

  async function loadFavorites(page: number): Promise<void> {
    const call = ++favoritesCall;
    const items = await fetchFavoriteReferences({ page, size: REFERENCES_PAGE_SIZE });
    if (call !== favoritesCall) return;
    favorites.value = page === 0 ? items : [...favorites.value, ...items];
    favoritesHasMore.value = items.length === REFERENCES_PAGE_SIZE;
  }

  async function loadReference(id: string): Promise<void> {
    reference.value = null;
    reference.value = await fetchReference(id);
  }

  async function loadMyAttempts(): Promise<void> {
    myAttempts.value = await fetchMyAttempts({ page: 0, size: ATTEMPTS_PAGE_SIZE });
  }

  async function setFavorite(id: string, favorite: boolean): Promise<void> {
    await (favorite ? putReferenceFavorite(id) : deleteReferenceFavorite(id));
    if (reference.value?.id === id) reference.value = { ...reference.value, favorite };
    catalog.value = catalog.value.map((item) => (item.id === id ? { ...item, favorite } : item));
    if (!favorite) favorites.value = favorites.value.filter((item) => item.id !== id);
  }

  async function attempt(id: string, photoId: string): Promise<AttemptDto> {
    return postAttempt(id, photoId);
  }

  useSessionReset(() => {
    catalog.value = [];
    favorites.value = [];
    reference.value = null;
    myAttempts.value = [];
  });

  return {
    catalog,
    catalogHasMore,
    favorites,
    favoritesHasMore,
    reference,
    myAttempts,
    loadCatalog,
    loadFavorites,
    loadReference,
    loadMyAttempts,
    setFavorite,
    attempt,
  };
});
