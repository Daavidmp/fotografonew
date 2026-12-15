import type { RouteLocationNormalized } from "vue-router";
import { authenticated } from "~/app/router/guards/authenticated";
import { notAuthenticated } from "~/app/router/guards/notAuthenticated";
import { staffOnly } from "~/app/router/guards/staffOnly";

/**
 * The only `beforeEach`. Order: the anonymous-only bounce, then "needs a session", then the per-view permission.
 * Each guard returns the redirect path or `undefined`; none calls `router.push()`.
 */
export async function guardChain(
  to: RouteLocationNormalized,
  from: RouteLocationNormalized,
): Promise<string | undefined> {
  if (to.meta.requiresUnauth) return notAuthenticated(to, from);

  if (to.meta.requiresAuth) {
    const authResult = authenticated(to, from);
    if (authResult !== undefined) return authResult;
    return staffOnly(to, from);
  }
  return undefined;
}
