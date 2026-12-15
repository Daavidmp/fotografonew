import type { RouteLocationRaw, Router } from "vue-router";

/**
 * Router adapter (infrastructure).
 *
 * Access to the active vue-router instance, wired once at startup by `app/main.ts`. Lets stores navigate
 * without `this.$router` (setup stores have no `this`) and without importing the router singleton,
 * which would close a router → guards → store → router cycle.
 */
let router: Router | null = null;

/** Wires the vue-router instance. Called once by `app/main.ts`. */
export function useRouter(instance: Router): void {
  router = instance;
}

/** Navigates to a route. A resolved no-op before the router is wired. */
export function push(to: RouteLocationRaw): Promise<unknown> {
  return router ? router.push(to) : Promise.resolve();
}
