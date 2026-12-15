import { computed, ref } from "vue";
import { defineStore } from "pinia";
import { ROLE } from "~/shared/constants/constants";
import {
  clearRefreshToken,
  readRefreshToken,
  saveRefreshToken,
} from "~/shared/infrastructure/tokenStorage";
import { push } from "~/shared/infrastructure/navigation";
import * as authService from "~/shared/services/auth.service";
import type { RegisterPayload, SessionDto, UserDto } from "~/shared/services/auth.service";

const STAFF_ROLES: string[] = [ROLE.CORRECTOR, ROLE.INSTRUCTOR, ROLE.ADMIN];

/**
 * The session: who is signed in and the tokens that prove it.
 *
 * The access token is memory-only; the refresh token lives in `tokenStorage`. Actions are happy-path (the calling
 * page owns the catch and shows the error inline).
 */
export const useAuthenticationStore = defineStore("authentication", () => {
  // ── State ──
  const accessToken = ref<string | null>(null);
  const userInfo = ref<UserDto | null>(null);

  // ── Getters ──
  const isAuthenticated = computed(() => accessToken.value !== null);
  const isStaff = computed(
    () => userInfo.value?.roles.some((role) => STAFF_ROLES.includes(role)) ?? false,
  );
  const isAdmin = computed(() => userInfo.value?.roles.includes(ROLE.ADMIN) ?? false);

  // ── Actions ──
  function adopt(session: SessionDto): void {
    accessToken.value = session.accessToken;
    saveRefreshToken(session.refreshToken);
  }

  async function login(credentials: { email: string; password: string }): Promise<void> {
    adopt(await authService.login(credentials));
    userInfo.value = await authService.fetchMe();
  }

  /** Creates the account and signs in with it. */
  async function register(payload: RegisterPayload): Promise<void> {
    await authService.register(payload);
    await login({ email: payload.email, password: payload.password });
  }

  // Single-flight: concurrent 401s share one rotation. The refresh token is single-use, so a second
  // call with the same token would look like theft to the backend and revoke every session.
  let refreshing: Promise<boolean> | null = null;

  /** Rotates the session; `false` when there is nothing to rotate or the backend refused (the session is dropped). */
  function refreshToken(): Promise<boolean> {
    refreshing ??= rotate().finally(() => {
      refreshing = null;
    });
    return refreshing;
  }

  async function rotate(): Promise<boolean> {
    const stored = readRefreshToken();
    if (!stored) return false;
    try {
      adopt(await authService.refresh(stored));
      return true;
    } catch {
      await logout({ withoutRest: true });
      return false;
    }
  }

  /** Restores the session on page load; the router is installed only after this resolves. */
  async function verify(): Promise<void> {
    if (!(await refreshToken())) return;
    try {
      userInfo.value = await authService.fetchMe();
    } catch {
      await logout({ withoutRest: true });
    }
  }

  /** `withoutRest` drops the local session only (the backend already refused it, calling it again would loop). */
  async function logout({ withoutRest = false }: { withoutRest?: boolean } = {}): Promise<void> {
    const stored = readRefreshToken();
    accessToken.value = null;
    userInfo.value = null;
    clearRefreshToken();
    if (!withoutRest && stored) {
      await authService.logout(stored).catch(() => undefined);
    }
    await push("/login");
  }

  return {
    accessToken,
    userInfo,
    isAuthenticated,
    isStaff,
    isAdmin,
    login,
    register,
    refreshToken,
    verify,
    logout,
  };
});
