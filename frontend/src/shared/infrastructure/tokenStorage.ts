/**
 * Storage adapter for the refresh token (infrastructure).
 *
 * The access token lives only in memory (the authentication store). The refresh token has to survive a reload, so
 * it goes to localStorage: the trade-off is exposure to XSS, mitigated by the single-use rotation the backend
 * enforces (a stolen token that is replayed revokes every session). Never log either token.
 */
const REFRESH_TOKEN_KEY = "pn.refreshToken";

export function readRefreshToken(): string | null {
  return localStorage.getItem(REFRESH_TOKEN_KEY);
}

export function saveRefreshToken(token: string): void {
  localStorage.setItem(REFRESH_TOKEN_KEY, token);
}

export function clearRefreshToken(): void {
  localStorage.removeItem(REFRESH_TOKEN_KEY);
}
