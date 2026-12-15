// @vitest-environment node
import { describe, expect, it } from "vitest";
import { authRoutes } from "./auth.routes";

describe("authRoutes", () => {
  it("should declare login and register as anonymous-only screens on the bare auth layout", () => {
    expect(authRoutes.map((route) => route.path)).toEqual(["/login", "/register"]);
    for (const route of authRoutes) {
      expect(route.meta).toEqual({ requiresUnauth: true, layout: "auth" });
    }
  });
});
