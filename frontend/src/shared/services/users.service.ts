import { apiService } from "~/shared/services/httpClient";

export const USERS_URLS = {
  profiles: "/api/users",
} as const;

export interface PublicProfileDto {
  id: string;
  displayName: string;
  staff: boolean;
  active: boolean;
  /** Public profile photo, `null` when the person has none. */
  avatarUrl?: string | null;
}

/** Public data of up to 50 people in one call; unknown ids are simply absent. */
export async function fetchPublicProfiles(ids: string[]): Promise<PublicProfileDto[]> {
  return (
    await apiService.get<PublicProfileDto[]>(USERS_URLS.profiles, {
      params: { ids: ids.join(",") },
    })
  ).data;
}
