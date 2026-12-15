import type { RouteRecordRaw } from "vue-router";

export const referencesRoutes: RouteRecordRaw[] = [
  {
    path: "/references",
    name: "references",
    component: () => import("./pages/ReferencesPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/references/:id",
    name: "reference-detail",
    component: () => import("./pages/ReferenceDetailPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
