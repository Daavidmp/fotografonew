import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const LESSONS_URLS = {
  catalog: "/api/lessons",
  favorites: "/api/lessons/favorites",
  completed: "/api/lessons/completed",
  continueWatching: "/api/lessons/continue",
  topics: "/api/topics",
  byId: (id: string) => `/api/lessons/${id}`,
  progress: (id: string) => `/api/lessons/${id}/progress`,
  complete: (id: string) => `/api/lessons/${id}/complete`,
  favorite: (id: string) => `/api/lessons/${id}/favorite`,
} as const;

export type LessonLevel = "BEGINNER" | "INTERMEDIATE" | "ADVANCED";

export interface ProgressDto {
  positionSeconds: number;
  completed: boolean;
}

export interface LessonItemDto {
  id: string;
  instructorId: string;
  title: string;
  description: string;
  level: LessonLevel;
  durationSeconds: number;
  thumbnailUrl: string | null;
  premiumOnly: boolean;
  locked: boolean;
  status: string;
  publishedAt: string | null;
  topics: string[];
  progress: ProgressDto | null;
  favorite: boolean;
}

export interface ChapterDto {
  position: number;
  title: string;
  startSeconds: number;
}

export interface LessonDetailDto extends Omit<LessonItemDto, "progress"> {
  /** `null` while the lesson is locked. */
  videoUrl: string | null;
  createdAt: string;
  updatedAt: string;
  chapters: ChapterDto[];
  progress: ProgressDto | null;
}

export interface TopicDto {
  code: string;
  name: string;
  sortOrder: number;
}

export interface CatalogParams {
  topic?: string;
  level?: string;
  q?: string;
  page: number;
  size: number;
}

export interface PageParams {
  page: number;
  size: number;
}

export async function fetchCatalog(params: CatalogParams): Promise<LessonItemDto[]> {
  return (await apiService.get<LessonItemDto[]>(LESSONS_URLS.catalog, { params: { ...params } }))
    .data;
}

export async function fetchFavorites(params: PageParams): Promise<LessonItemDto[]> {
  return (await apiService.get<LessonItemDto[]>(LESSONS_URLS.favorites, { params: { ...params } }))
    .data;
}

/** The lessons this person finished, last finished first. */
export async function fetchCompleted(params: PageParams): Promise<LessonItemDto[]> {
  return (await apiService.get<LessonItemDto[]>(LESSONS_URLS.completed, { params: { ...params } }))
    .data;
}

export async function fetchContinue(): Promise<LessonItemDto[]> {
  return (await apiService.get<LessonItemDto[]>(LESSONS_URLS.continueWatching)).data;
}

export async function fetchTopics(): Promise<TopicDto[]> {
  return (await apiService.get<TopicDto[]>(LESSONS_URLS.topics)).data;
}

export async function fetchLesson(id: string): Promise<LessonDetailDto> {
  return (await apiService.get<LessonDetailDto>(LESSONS_URLS.byId(id))).data;
}

/** Saved every few seconds while the video plays: a failure must not toast on every tick. */
export async function putProgress(id: string, positionSeconds: number): Promise<ProgressDto> {
  return (
    await apiService.put<ProgressDto>(
      LESSONS_URLS.progress(id),
      { positionSeconds },
      { skipFeedbackInterceptor: true },
    )
  ).data;
}

export async function postComplete(id: string): Promise<ProgressDto> {
  return (await apiService.post<ProgressDto>(LESSONS_URLS.complete(id))).data;
}

export async function putFavorite(id: string): Promise<void> {
  await apiService.put<void>(LESSONS_URLS.favorite(id));
}

export async function deleteFavorite(id: string): Promise<void> {
  await apiService.delete<void>(LESSONS_URLS.favorite(id));
}
