// @vitest-environment node
import { describe, expect, it } from "vitest";
import { dashboardRoutes } from "./dashboard.routes";

describe("dashboardRoutes", () => {
  it("should serve the home page at the root for signed-in people, inside the app shell", () => {
    expect(dashboardRoutes).toHaveLength(1);
    expect(dashboardRoutes[0]).toMatchObject({
      path: "/",
      meta: { requiresAuth: true, layout: "app" },
    });
  });
});
