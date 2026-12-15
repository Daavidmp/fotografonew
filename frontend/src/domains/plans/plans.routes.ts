import type { RouteRecordRaw } from "vue-router";

export const plansRoutes: RouteRecordRaw[] = [
  {
    path: "/plans",
    name: "plans",
    component: () => import("./pages/PlansPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
