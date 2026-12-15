// @vitest-environment node
import { describe, expect, it } from "vitest";
import { challengesRoutes } from "./challenges.routes";

describe("challengesRoutes", () => {
  it("should declare the catalogue and the detail as authenticated screens on the app layout", () => {
    expect(challengesRoutes.map((route) => route.path)).toEqual(["/challenges", "/challenges/:id"]);
    for (const route of challengesRoutes) {
      expect(route.meta).toEqual({ requiresAuth: true, layout: "app" });
    }
  });
});
