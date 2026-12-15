import type { RouteRecordRaw } from "vue-router";

export const challengesRoutes: RouteRecordRaw[] = [
  {
    path: "/challenges",
    name: "challenges",
    component: () => import("./pages/ChallengesPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/challenges/:id",
    name: "challenge-detail",
    component: () => import("./pages/ChallengeDetailPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
