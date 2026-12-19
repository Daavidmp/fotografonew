import type { RouteRecordRaw } from "vue-router";

// There is no general chat: the only conversations are the ones of a correction, opened from that correction.
export const chatRoutes: RouteRecordRaw[] = [
  {
    path: "/chat/:id",
    name: "chat-thread",
    component: () => import("./pages/ChatThreadPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
