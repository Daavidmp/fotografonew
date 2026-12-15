import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const PROGRESS_URLS = {
  me: "/api/progress/me",
  xp: "/api/progress/me/xp",
} as const;

export interface LevelDto {
  number: number;
  name: string;
  minXp: number;
  /** `null` at the top level. */
  nextLevelMinXp: number | null;
}

export interface BadgeDto {
  code: string;
  name: string;
  description: string;
  /** Backend icon name (camera, target, sun, film, flame, trophy…). */
  icon: string;
  /** `null` for a badge not earned yet. */
  awardedAt: string | null;
}

export interface ProgressDto {
  totalXp: number;
  level: LevelDto;
  /** `null` at the top level. */
  xpToNextLevel: number | null;
  streakDays: number;
  badges: BadgeDto[];
  availableBadges: BadgeDto[];
}

export interface XpEntryDto {
  id: number;
  amount: number;
  /** LESSON, CHALLENGE, CORRECTION, REFERENCE, STREAK or BADGE. */
  sourceType: string;
  sourceId: string | null;
  createdAt: string;
}

export async function fetchProgress(signal?: AbortSignal): Promise<ProgressDto> {
  return (await apiService.get<ProgressDto>(PROGRESS_URLS.me, { signal })).data;
}

/** One page of the XP ledger, newest first; zero-based page. */
export async function fetchXpEntries(
  page: number,
  size: number,
  signal?: AbortSignal,
): Promise<XpEntryDto[]> {
  return (await apiService.get<XpEntryDto[]>(PROGRESS_URLS.xp, { params: { page, size }, signal }))
    .data;
}
