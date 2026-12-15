import { createRouter, createWebHistory, type RouteRecordRaw } from "vue-router";
import { accountRoutes } from "~/domains/account/account.routes";
import { authRoutes } from "~/domains/auth/auth.routes";
import { guardChain } from "~/app/router/guardChain";

// The router is the assembler: it spreads the route records each domain owns and keeps only the cross-cutting bits
// (array order, the catch-all, the single beforeEach). A route record is the one deep import `app` is allowed.
const routes: RouteRecordRaw[] = [
  ...authRoutes,
  ...accountRoutes,
  { path: "/:pathMatch(.*)*", redirect: "/" }, // the catch-all stays LAST: it is the router's job, not a domain's
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
});

router.beforeEach(guardChain);

export default router;
