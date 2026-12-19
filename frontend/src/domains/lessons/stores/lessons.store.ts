import { ref } from "vue";
import { defineStore } from "pinia";
import { useCachedCatalogue } from "~/shared/composables/useCachedCatalogue";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  deleteFavorite,
  fetchCatalog,
  fetchCompleted,
  fetchContinue,
  fetchFavorites,
  fetchLesson,
  fetchTopics,
  postComplete,
  putFavorite,
  putProgress,
  type LessonDetailDto,
  type LessonItemDto,
} from "../services/lessons.service";
import { toTopicOptions } from "../transformers/lessons.transformer";

export const LESSONS_PAGE_SIZE = 12;
const MY_COURSES_PAGE_SIZE = 100;

export interface LessonFilters {
  topic: string;
  level: string;
  q: string;
}

export const useLessonsStore = defineStore("lessons", () => {
  // ── State ──
  const catalog = ref<LessonItemDto[]>([]);
  const catalogHasMore = ref(false);
  const favorites = ref<LessonItemDto[]>([]);
  const favoritesHasMore = ref(false);
  const continueList = ref<LessonItemDto[]>([]);
  const completed = ref<LessonItemDto[]>([]);
  const lesson = ref<LessonDetailDto | null>(null);
  const topics = useCachedCatalogue(fetchTopics, toTopicOptions);

  // A slow earlier response must not overwrite the page of a newer filter.
  let catalogCall = 0;
  let favoritesCall = 0;

  // ── Actions ──
  async function loadCatalog(filters: LessonFilters, page: number): Promise<void> {
    const call = ++catalogCall;
    const items = await fetchCatalog({
      topic: filters.topic || undefined,
      level: filters.level || undefined,
      q: filters.q.trim() || undefined,
      page,
      size: LESSONS_PAGE_SIZE,
    });
    if (call !== catalogCall) return;
    catalog.value = page === 0 ? items : [...catalog.value, ...items];
    catalogHasMore.value = items.length === LESSONS_PAGE_SIZE;
  }

  async function loadFavorites(page: number): Promise<void> {
    const call = ++favoritesCall;
    const items = await fetchFavorites({ page, size: LESSONS_PAGE_SIZE });
    if (call !== favoritesCall) return;
    favorites.value = page === 0 ? items : [...favorites.value, ...items];
    favoritesHasMore.value = items.length === LESSONS_PAGE_SIZE;
  }

  /** The profile shows them all in one go: a person finishes few enough lessons for one large page. */
  async function loadCompleted(): Promise<void> {
    completed.value = await fetchCompleted({ page: 0, size: MY_COURSES_PAGE_SIZE });
  }

  async function loadContinue(): Promise<void> {
    continueList.value = await fetchContinue();
  }

  async function loadLesson(id: string): Promise<void> {
    lesson.value = null;
    lesson.value = await fetchLesson(id);
  }

  async function saveProgress(id: string, positionSeconds: number): Promise<void> {
    await putProgress(id, positionSeconds);
  }

  async function complete(id: string): Promise<void> {
    const progress = await postComplete(id);
    if (lesson.value?.id === id) lesson.value = { ...lesson.value, progress };
  }

  async function setFavorite(id: string, favorite: boolean): Promise<void> {
    await (favorite ? putFavorite(id) : deleteFavorite(id));
    if (lesson.value?.id === id) lesson.value = { ...lesson.value, favorite };
    for (const list of [catalog, continueList, completed]) {
      list.value = list.value.map((item) => (item.id === id ? { ...item, favorite } : item));
    }
    if (!favorite) favorites.value = favorites.value.filter((item) => item.id !== id);
  }

  useSessionReset(() => {
    catalog.value = [];
    favorites.value = [];
    continueList.value = [];
    completed.value = [];
    lesson.value = null;
  });

  return {
    catalog,
    catalogHasMore,
    favorites,
    favoritesHasMore,
    continueList,
    completed,
    lesson,
    topicOptions: topics.get,
    ensureTopics: topics.ensure,
    loadCatalog,
    loadFavorites,
    loadContinue,
    loadCompleted,
    loadLesson,
    saveProgress,
    complete,
    setFavorite,
  };
});
