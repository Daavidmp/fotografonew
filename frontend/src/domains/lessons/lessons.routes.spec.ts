// @vitest-environment node
import { describe, expect, it } from "vitest";
import { lessonsRoutes } from "./lessons.routes";

describe("lessonsRoutes", () => {
  it("should declare the catalogue and the detail as authenticated screens on the app layout", () => {
    expect(lessonsRoutes.map((route) => route.path)).toEqual(["/lessons", "/lessons/:id"]);
    for (const route of lessonsRoutes) {
      expect(route.meta).toEqual({ requiresAuth: true, layout: "app" });
    }
  });
});
