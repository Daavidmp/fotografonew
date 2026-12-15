import type { RouteLocationNormalized } from "vue-router";
import { useAuthenticationStore } from "~/shared/stores/authentication";

/** Anonymous visitors go to the login screen. */
export function authenticated(
  _to: RouteLocationNormalized,
  _from: RouteLocationNormalized,
): string | undefined {
  if (!useAuthenticationStore().isAuthenticated) return "/login";
  return undefined;
}
