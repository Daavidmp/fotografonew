import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const CHALLENGES_URLS = {
  collection: "/api/challenges",
  daily: "/api/challenges/daily",
  mySubmissions: "/api/challenges/submissions/mine",
  byId: (id: string) => `/api/challenges/${id}`,
  submissions: (id: string) => `/api/challenges/${id}/submissions`,
} as const;

export type ChallengeCategory = "PORTRAIT" | "LANDSCAPE" | "STREET" | "NIGHT" | "MACRO" | "FREE";

export interface ChallengeSummaryDto {
  id: string;
  title: string;
  description: string;
  category: ChallengeCategory;
  minLevel: number;
  xpReward: number;
  estimatedMinutes: number | null;
  thumbnailUrl: string | null;
  lessonId: string | null;
  locked: boolean;
  submitted: boolean;
}

export interface TipDto {
  topicCode: string | null;
  title: string;
  body: string;
}

export interface ChallengeDetailDto extends ChallengeSummaryDto {
  tips: TipDto[];
}

export interface SubmissionDto {
  id: string;
  challengeId: string;
  photoId: string;
  status: "SUBMITTED" | "REVIEWED";
  xpAwarded: number;
  submittedAt: string;
}

export interface MySubmissionDto extends Omit<SubmissionDto, "photoId"> {
  challengeTitle: string;
  photoId: string;
  /** `null` when the photo no longer exists. */
  photoUrl: string | null;
  photoUrlExpiresAt: string | null;
}

export interface ChallengesParams {
  category?: string;
  page: number;
  size: number;
}

export interface PageParams {
  page: number;
  size: number;
}

export async function fetchChallenges(params: ChallengesParams): Promise<ChallengeSummaryDto[]> {
  return (
    await apiService.get<ChallengeSummaryDto[]>(CHALLENGES_URLS.collection, {
      params: { ...params },
    })
  ).data;
}

/** A 404 just means there is no challenge today: the card shows that itself, so no toast. */
export async function fetchDailyChallenge(): Promise<ChallengeDetailDto> {
  return (
    await apiService.get<ChallengeDetailDto>(CHALLENGES_URLS.daily, {
      skipFeedbackInterceptor: true,
    })
  ).data;
}

export async function fetchChallenge(id: string): Promise<ChallengeDetailDto> {
  return (await apiService.get<ChallengeDetailDto>(CHALLENGES_URLS.byId(id))).data;
}

export async function fetchMySubmissions(params: PageParams): Promise<MySubmissionDto[]> {
  return (
    await apiService.get<MySubmissionDto[]>(CHALLENGES_URLS.mySubmissions, {
      params: { ...params },
    })
  ).data;
}

/** The form shows 403 / 409 / 422 inline, so the interceptor does not toast. */
export async function postSubmission(id: string, photoId: string): Promise<SubmissionDto> {
  return (
    await apiService.post<SubmissionDto>(
      CHALLENGES_URLS.submissions(id),
      { photoId },
      { skipFeedbackInterceptor: true },
    )
  ).data;
}
