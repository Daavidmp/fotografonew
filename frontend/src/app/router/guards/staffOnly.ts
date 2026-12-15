import type { RouteLocationNormalized } from "vue-router";
import { useAuthenticationStore } from "~/shared/stores/authentication";

/** Pages for correctors, instructors and admins; a student is sent home. A no-op for any other route. */
export function staffOnly(
  to: RouteLocationNormalized,
  _from: RouteLocationNormalized,
): string | undefined {
  if (!to.meta.requiresStaff) return undefined;
  return useAuthenticationStore().isStaff ? undefined : "/";
}
