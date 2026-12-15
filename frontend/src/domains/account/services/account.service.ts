import { apiService } from "~/shared/services/httpClient";
import type { UserDto } from "~/shared/services/auth.service";

export const ACCOUNT_URLS = {
  me: "/api/me",
  verifyPassword: "/api/me/verify-password",
} as const;

/** Only what changes travels; `currentPassword` always does. */
export interface AccountUpdatePayload {
  currentPassword: string;
  displayName?: string;
  email?: string;
  experienceLevel?: string;
  newPassword?: string;
}

// The account card explains a wrong password or a taken email itself, so the interceptor must not toast.
const INLINE_ERRORS = { skipFeedbackInterceptor: true } as const;

/** Resolves when the password is the user's; a wrong one rejects with a 403. */
export async function verifyPassword(password: string): Promise<void> {
  await apiService.post(ACCOUNT_URLS.verifyPassword, { password }, INLINE_ERRORS);
}

export async function updateAccount(payload: AccountUpdatePayload): Promise<UserDto> {
  return (await apiService.patch<UserDto>(ACCOUNT_URLS.me, payload, INLINE_ERRORS)).data;
}
