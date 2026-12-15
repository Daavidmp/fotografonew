// @vitest-environment node
import { describe, expect, it } from "vitest";
import { referencesRoutes } from "./references.routes";

describe("referencesRoutes", () => {
  it("should declare the catalogue and the detail as authenticated screens on the app layout", () => {
    expect(referencesRoutes.map((route) => route.path)).toEqual(["/references", "/references/:id"]);
    for (const route of referencesRoutes) {
      expect(route.meta).toEqual({ requiresAuth: true, layout: "app" });
    }
  });
});
