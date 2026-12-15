import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const PHOTOS_URLS = {
  collection: "/api/photos",
  byId: (id: string) => `/api/photos/${id}`,
} as const;

export interface PhotoDto {
  id: string;
  contentType: string;
  sizeBytes: number;
  width: number;
  height: number;
  createdAt: string;
}

export interface PhotoWithUrlDto extends PhotoDto {
  /** Temporary link to the file; it expires at `urlExpiresAt`. */
  url: string;
  urlExpiresAt: string;
}

/** The upload form's own errors (wrong format, too large) are shown inline, so the interceptor does not toast. */
export async function uploadPhoto(file: File, signal?: AbortSignal): Promise<PhotoDto> {
  const body = new FormData();
  body.append("file", file);
  return (
    await apiService.post<PhotoDto>(PHOTOS_URLS.collection, body, {
      signal,
      skipFeedbackInterceptor: true,
    })
  ).data;
}

export async function fetchPhoto(id: string): Promise<PhotoWithUrlDto> {
  return (await apiService.get<PhotoWithUrlDto>(PHOTOS_URLS.byId(id))).data;
}
