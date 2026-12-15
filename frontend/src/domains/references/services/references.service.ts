import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const REFERENCES_URLS = {
  collection: "/api/references",
  favorites: "/api/references/favorites",
  myAttempts: "/api/references/attempts/mine",
  byId: (id: string) => `/api/references/${id}`,
  favorite: (id: string) => `/api/references/${id}/favorite`,
  attempts: (id: string) => `/api/references/${id}/attempts`,
} as const;

export type ReferenceKind = "FILM" | "PAINTING" | "PHOTOGRAPHER";
export type ReferenceDifficulty = "BEGINNER" | "INTERMEDIATE" | "ADVANCED";
export type GuideAspect = "LIGHT" | "LENS" | "EXPOSURE" | "COLOR" | "COMPOSITION";

export interface ReferenceSummaryDto {
  id: string;
  title: string;
  kind: ReferenceKind;
  description: string;
  imageUrl: string;
  difficulty: ReferenceDifficulty;
  favorite: boolean;
}

export interface GuideDto {
  aspect: GuideAspect;
  body: string;
}

export interface ReferenceDetailDto extends ReferenceSummaryDto {
  guides: GuideDto[];
}

export interface AttemptDto {
  id: string;
  referenceId: string;
  photoId: string;
  xpAwarded: number;
  createdAt: string;
}

export interface MyAttemptDto {
  id: string;
  referenceId: string;
  referenceTitle: string;
  photoId: string;
  /** `null` when the photo no longer exists. */
  photoUrl: string | null;
  photoUrlExpiresAt: string | null;
  createdAt: string;
}

export interface ReferencesParams {
  kind?: string;
  difficulty?: string;
  page: number;
  size: number;
}

export interface PageParams {
  page: number;
  size: number;
}

export async function fetchReferences(params: ReferencesParams): Promise<ReferenceSummaryDto[]> {
  return (
    await apiService.get<ReferenceSummaryDto[]>(REFERENCES_URLS.collection, {
      params: { ...params },
    })
  ).data;
}

export async function fetchFavoriteReferences(params: PageParams): Promise<ReferenceSummaryDto[]> {
  return (
    await apiService.get<ReferenceSummaryDto[]>(REFERENCES_URLS.favorites, {
      params: { ...params },
    })
  ).data;
}

export async function fetchReference(id: string): Promise<ReferenceDetailDto> {
  return (await apiService.get<ReferenceDetailDto>(REFERENCES_URLS.byId(id))).data;
}

export async function fetchMyAttempts(params: PageParams): Promise<MyAttemptDto[]> {
  return (
    await apiService.get<MyAttemptDto[]>(REFERENCES_URLS.myAttempts, { params: { ...params } })
  ).data;
}

export async function putReferenceFavorite(id: string): Promise<void> {
  await apiService.put<void>(REFERENCES_URLS.favorite(id));
}

export async function deleteReferenceFavorite(id: string): Promise<void> {
  await apiService.delete<void>(REFERENCES_URLS.favorite(id));
}

/** The form shows the refusal (invalid photo, unknown reference) inline, so the interceptor does not toast. */
export async function postAttempt(id: string, photoId: string): Promise<AttemptDto> {
  return (
    await apiService.post<AttemptDto>(
      REFERENCES_URLS.attempts(id),
      { photoId },
      { skipFeedbackInterceptor: true },
    )
  ).data;
}
