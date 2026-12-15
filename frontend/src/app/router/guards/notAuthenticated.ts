import type { RouteLocationNormalized } from "vue-router";
import { useAuthenticationStore } from "~/shared/stores/authentication";

/** Login and register are only for anonymous visitors: a signed-in one is sent home. */
export function notAuthenticated(
  _to: RouteLocationNormalized,
  _from: RouteLocationNormalized,
): string | undefined {
  if (useAuthenticationStore().isAuthenticated) return "/";
  return undefined;
}
