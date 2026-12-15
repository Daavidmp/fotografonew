// @vitest-environment node
import { describe, expect, it } from "vitest";
import { bookingsRoutes } from "./bookings.routes";

describe("bookingsRoutes", () => {
  it("should declare the four screens in the app layout behind a session", () => {
    expect(bookingsRoutes.map((route) => route.path)).toEqual([
      "/teachers",
      "/teachers/:id",
      "/bookings",
      "/staff/agenda",
    ]);
    for (const route of bookingsRoutes) {
      expect(route.meta).toMatchObject({ requiresAuth: true, layout: "app" });
    }
  });

  it("should require staff only for the agenda", () => {
    expect(
      bookingsRoutes.filter((route) => route.meta?.requiresStaff).map((route) => route.path),
    ).toEqual(["/staff/agenda"]);
  });
});
