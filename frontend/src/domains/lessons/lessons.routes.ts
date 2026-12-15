import type { RouteRecordRaw } from "vue-router";

export const lessonsRoutes: RouteRecordRaw[] = [
  {
    path: "/lessons",
    name: "lessons",
    component: () => import("./pages/LessonsPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/lessons/:id",
    name: "lesson-detail",
    component: () => import("./pages/LessonDetailPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
