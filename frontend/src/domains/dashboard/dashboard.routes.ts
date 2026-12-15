import type { RouteRecordRaw } from "vue-router";

export const dashboardRoutes: RouteRecordRaw[] = [
  {
    path: "/",
    name: "home",
    component: () => import("./pages/DashboardPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
