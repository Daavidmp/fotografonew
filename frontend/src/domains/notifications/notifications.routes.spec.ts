// @vitest-environment node
import { describe, expect, it } from "vitest";
import { notificationsRoutes } from "./notifications.routes";

describe("notificationsRoutes", () => {
  it("should declare /notifications as a signed-in screen on the app layout", () => {
    expect(notificationsRoutes.map((route) => route.path)).toEqual(["/notifications"]);
    expect(notificationsRoutes[0]?.meta).toEqual({ requiresAuth: true, layout: "app" });
  });
});
