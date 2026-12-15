// @vitest-environment node
import { describe, expect, it } from "vitest";
import { plansRoutes } from "./plans.routes";

describe("plansRoutes", () => {
  it("should declare /plans as a signed-in screen on the app layout", () => {
    expect(plansRoutes.map((route) => route.path)).toEqual(["/plans"]);
    expect(plansRoutes[0]?.meta).toEqual({ requiresAuth: true, layout: "app" });
  });
});
