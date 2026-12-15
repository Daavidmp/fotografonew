import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const CORRECTIONS_URLS = {
  collection: "/api/corrections",
  mine: "/api/corrections/mine",
  queue: "/api/corrections/queue",
  byId: (id: string) => `/api/corrections/${id}`,
  accept: (id: string) => `/api/corrections/${id}/accept`,
  complete: (id: string) => `/api/corrections/${id}/complete`,
  cancel: (id: string) => `/api/corrections/${id}/cancel`,
} as const;

export const TOPICS = [
  "FRAMING",
  "LIGHT",
  "FOCUS",
  "COLOR",
  "RETOUCH",
  "EXPOSURE",
  "ISO",
  "APERTURE",
  "SHUTTER",
  "COMPOSITION",
  "POSTPRODUCTION",
] as const;

export type Topic = (typeof TOPICS)[number];
export type CorrectionStatus = "REQUESTED" | "IN_PROGRESS" | "COMPLETED" | "CANCELLED";

export interface CorrectionSummaryDto {
  id: string;
  photoId: string;
  status: CorrectionStatus;
  topics: Topic[];
  marks: number;
  suggestions: number;
  requestedAt: string;
  acceptedAt: string | null;
  completedAt: string | null;
}

export interface MarkDto {
  number: number;
  x: number;
  y: number;
}

export interface SuggestionDto {
  position: number;
  title: string;
  detail: string | null;
  x: number | null;
  y: number | null;
}

export interface CropDto {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface CorrectionDto {
  id: string;
  photoId: string;
  studentId: string;
  correctorId: string | null;
  status: CorrectionStatus;
  topics: Topic[];
  marks: MarkDto[];
  note: string | null;
  requestedAt: string;
  acceptedAt: string | null;
  completedAt: string | null;
  suggestions: SuggestionDto[];
  crop: CropDto | null;
  /** `null` when the student deleted the photo after asking. */
  photo: { url: string; expiresAt: string } | null;
}

export interface RequestCorrectionPayload {
  photoId: string;
  topics: Topic[];
  marks: { x: number; y: number }[];
  note?: string;
}

export interface CompleteCorrectionPayload {
  suggestions: { title: string; detail?: string; x?: number; y?: number }[];
  crop?: CropDto;
}

const HTTP_PAYMENT_REQUIRED = 402;
const HTTP_CONFLICT = 409;

/** The request form explains an exhausted monthly quota inline (with a link to the plans), so only 402 skips the toast. */
export async function requestCorrection(payload: RequestCorrectionPayload): Promise<CorrectionDto> {
  return (
    await apiService.post<CorrectionDto>(CORRECTIONS_URLS.collection, payload, {
      skipFeedbackInterceptor: (error) => error.response?.status === HTTP_PAYMENT_REQUIRED,
    })
  ).data;
}

export async function fetchMine(page: number, size: number): Promise<CorrectionSummaryDto[]> {
  return (
    await apiService.get<CorrectionSummaryDto[]>(CORRECTIONS_URLS.mine, { params: { page, size } })
  ).data;
}

export async function fetchQueue(page: number, size: number): Promise<CorrectionSummaryDto[]> {
  return (
    await apiService.get<CorrectionSummaryDto[]>(CORRECTIONS_URLS.queue, { params: { page, size } })
  ).data;
}

export async function fetchCorrection(id: string): Promise<CorrectionDto> {
  return (await apiService.get<CorrectionDto>(CORRECTIONS_URLS.byId(id))).data;
}

/** The queue explains a lost race (409) inline by refreshing itself, so only 409 skips the toast. */
export async function acceptCorrection(id: string): Promise<CorrectionDto> {
  return (
    await apiService.post<CorrectionDto>(CORRECTIONS_URLS.accept(id), undefined, {
      skipFeedbackInterceptor: (error) => error.response?.status === HTTP_CONFLICT,
    })
  ).data;
}

export async function completeCorrection(
  id: string,
  payload: CompleteCorrectionPayload,
): Promise<CorrectionDto> {
  return (await apiService.post<CorrectionDto>(CORRECTIONS_URLS.complete(id), payload)).data;
}

export async function cancelCorrection(id: string): Promise<void> {
  await apiService.post<void>(CORRECTIONS_URLS.cancel(id));
}
