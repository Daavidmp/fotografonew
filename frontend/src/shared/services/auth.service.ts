import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const AUTH_URLS = {
  register: "/api/auth/register",
  login: "/api/auth/login",
  refresh: "/api/auth/refresh",
  logout: "/api/auth/logout",
  me: "/api/me",
} as const;

export interface SessionDto {
  accessToken: string;
  tokenType: string;
  expiresAt: string;
  refreshToken: string;
  refreshTokenExpiresAt: string;
}

export interface UserDto {
  id: string;
  email: string;
  displayName: string;
  experienceLevel: string | null;
  roles: string[];
  createdAt: string;
  /** Profile photo, `null` when none. */
  avatarUrl?: string | null;
}

export interface RegisterPayload {
  email: string;
  password: string;
  displayName: string;
  experienceLevel?: string;
}

// The auth forms show their errors inline, so none of these calls lets the interceptor toast.
const INLINE_ERRORS = { skipFeedbackInterceptor: true } as const;

export async function register(payload: RegisterPayload): Promise<UserDto> {
  return (await apiService.post<UserDto>(AUTH_URLS.register, payload, INLINE_ERRORS)).data;
}

export async function login(payload: { email: string; password: string }): Promise<SessionDto> {
  return (await apiService.post<SessionDto>(AUTH_URLS.login, payload, INLINE_ERRORS)).data;
}

export async function refresh(refreshToken: string): Promise<SessionDto> {
  return (await apiService.post<SessionDto>(AUTH_URLS.refresh, { refreshToken }, INLINE_ERRORS))
    .data;
}

export async function logout(refreshToken: string): Promise<void> {
  await apiService.post(AUTH_URLS.logout, { refreshToken }, INLINE_ERRORS);
}

export async function fetchMe(): Promise<UserDto> {
  return (await apiService.get<UserDto>(AUTH_URLS.me)).data;
}
