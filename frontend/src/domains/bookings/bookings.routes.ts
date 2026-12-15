import type { RouteRecordRaw } from "vue-router";

export const bookingsRoutes: RouteRecordRaw[] = [
  {
    path: "/teachers",
    name: "teachers",
    component: () => import("./pages/TeachersPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/teachers/:id",
    name: "teacher-profile",
    component: () => import("./pages/TeacherProfilePage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/bookings",
    name: "bookings",
    component: () => import("./pages/BookingsPage.vue"),
    meta: { requiresAuth: true, layout: "app" },
  },
  {
    path: "/staff/agenda",
    name: "staff-agenda",
    component: () => import("./pages/AgendaPage.vue"),
    meta: { requiresAuth: true, requiresStaff: true, layout: "app" },
  },
];
