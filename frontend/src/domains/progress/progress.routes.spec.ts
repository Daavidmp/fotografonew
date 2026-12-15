// @vitest-environment node
import { describe, expect, it } from "vitest";
import { progressRoutes } from "./progress.routes";

describe("progressRoutes", () => {
  it("should declare /progress as a signed-in screen on the app layout", () => {
    expect(progressRoutes.map((route) => route.path)).toEqual(["/progress"]);
    expect(progressRoutes[0]?.meta).toEqual({ requiresAuth: true, layout: "app" });
  });
});
