// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import type { RouteLocationNormalized } from "vue-router";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { guardChain } from "./guardChain";

vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/shared/infrastructure/tokenStorage", () => ({
  readRefreshToken: vi.fn(() => null),
  saveRefreshToken: vi.fn(),
  clearRefreshToken: vi.fn(),
}));

const route = (meta: RouteLocationNormalized["meta"]) =>
  ({ path: "/x", meta }) as RouteLocationNormalized;
const from = route({});

function signIn(roles: string[]): void {
  const store = useAuthenticationStore();
  store.accessToken = "tok";
  store.userInfo = {
    id: "u",
    email: "a@b.c",
    displayName: "A",
    experienceLevel: null,
    roles,
    createdAt: "",
  };
}

describe("guardChain", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should send an anonymous visitor of a protected page to the login", async () => {
    expect(await guardChain(route({ requiresAuth: true }), from)).toBe("/login");
  });

  it("should let a signed-in person into a protected page", async () => {
    signIn(["STUDENT"]);

    expect(await guardChain(route({ requiresAuth: true }), from)).toBeUndefined();
  });

  it("should send a signed-in person away from the login and register screens", async () => {
    signIn(["STUDENT"]);

    expect(await guardChain(route({ requiresUnauth: true }), from)).toBe("/");
  });

  it("should let an anonymous visitor reach the login", async () => {
    expect(await guardChain(route({ requiresUnauth: true }), from)).toBeUndefined();
  });

  it("should keep students out of staff pages and let staff in", async () => {
    signIn(["STUDENT"]);
    expect(await guardChain(route({ requiresAuth: true, requiresStaff: true }), from)).toBe("/");

    setActivePinia(createPinia());
    signIn(["STUDENT", "CORRECTOR"]);
    expect(
      await guardChain(route({ requiresAuth: true, requiresStaff: true }), from),
    ).toBeUndefined();
  });

  it("should check the session before the role, so an anonymous visitor lands on the login, not on home", async () => {
    expect(await guardChain(route({ requiresAuth: true, requiresStaff: true }), from)).toBe(
      "/login",
    );
  });

  it("should not touch a route that declares no requirement", async () => {
    expect(await guardChain(route({}), from)).toBeUndefined();
  });
});
