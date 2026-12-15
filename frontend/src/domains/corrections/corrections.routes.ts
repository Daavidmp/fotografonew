import type { RouteRecordRaw } from "vue-router";

export const correctionsRoutes: RouteRecordRaw[] = [
  {
    path: "/corrections",
    name: "corrections",
    component: () => import("./pages/CorrectionsPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  // Declared before `/corrections/:id` so "new" is never read as an id.
  {
    path: "/corrections/new",
    name: "correction-new",
    component: () => import("./pages/CorrectionNewPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/corrections/:id",
    name: "correction-detail",
    component: () => import("./pages/CorrectionDetailPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/corrector/queue",
    name: "corrector-queue",
    component: () => import("./pages/CorrectorQueuePage.vue"),
    meta: { requiresAuth: true, requiresStaff: true, layout: "app" },
  },
];
