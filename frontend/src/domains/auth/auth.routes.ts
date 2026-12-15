import type { RouteRecordRaw } from "vue-router";

export const authRoutes: RouteRecordRaw[] = [
  {
    path: "/login",
    name: "login",
    // The lazy import keeps each page in its own chunk.
    component: () => import("./pages/LoginPage.vue"),
    meta: { requiresUnauth: true, layout: "auth" },
  },
  {
    path: "/register",
    name: "register",
    component: () => import("./pages/RegisterPage.vue"),
    meta: { requiresUnauth: true, layout: "auth" },
  },
];
