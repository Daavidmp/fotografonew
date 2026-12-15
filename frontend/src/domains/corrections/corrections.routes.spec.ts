// @vitest-environment node
import { describe, expect, it } from "vitest";
import { correctionsRoutes } from "./corrections.routes";

describe("correctionsRoutes", () => {
  it("should declare 'new' before the id route so it is never read as an id", () => {
    const paths = correctionsRoutes.map((route) => route.path);

    expect(paths).toEqual([
      "/corrections",
      "/corrections/new",
      "/corrections/:id",
      "/corrector/queue",
    ]);
  });

  it("should require a session on the app layout and staff only on the queue", () => {
    for (const route of correctionsRoutes) {
      expect(route.meta).toMatchObject({ requiresAuth: true, layout: "app" });
    }
    expect(
      correctionsRoutes.filter((route) => route.meta?.requiresStaff).map((route) => route.path),
    ).toEqual(["/corrector/queue"]);
  });
});
