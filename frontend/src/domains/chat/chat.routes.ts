import type { RouteRecordRaw } from "vue-router";

export const chatRoutes: RouteRecordRaw[] = [
  {
    path: "/chat",
    name: "chat",
    component: () => import("./pages/ChatPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/chat/:id",
    name: "chat-thread",
    component: () => import("./pages/ChatThreadPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
];
