import type { RouteRecordRaw } from "vue-router";

export const progressRoutes: RouteRecordRaw[] = [
  {
    path: "/progress",
    name: "progress",
    component: () => import("./pages/ProgressPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
