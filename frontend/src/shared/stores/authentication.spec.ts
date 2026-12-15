// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as authService from "~/shared/services/auth.service";
import * as navigation from "~/shared/infrastructure/navigation";
import { readRefreshToken, saveRefreshToken } from "~/shared/infrastructure/tokenStorage";
import { useAuthenticationStore } from "./authentication";

vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));

const storage = new Map<string, string>();
vi.mock("~/shared/infrastructure/tokenStorage", () => ({
  readRefreshToken: vi.fn(() => storage.get("refresh") ?? null),
  saveRefreshToken: vi.fn((token: string) => storage.set("refresh", token)),
  clearRefreshToken: vi.fn(() => storage.delete("refresh")),
}));

const session = (suffix: string) => ({
  accessToken: `access-${suffix}`,
  tokenType: "Bearer",
  expiresAt: "2026-12-15T10:30:00Z",
  refreshToken: `refresh-${suffix}`,
  refreshTokenExpiresAt: "2027-01-14T10:00:00Z",
});
const user = (roles: string[] = ["STUDENT"]) => ({
  id: "u1",
  email: "ana@mail.com",
  displayName: "Ana",
  experienceLevel: null,
  roles,
  createdAt: "2026-12-01T00:00:00Z",
});

describe("authentication store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    storage.clear();
    setActivePinia(createPinia());
  });

  it("should keep the access token in memory and the refresh token in storage when logging in", async () => {
    vi.mocked(authService.login).mockResolvedValue(session("1"));
    vi.mocked(authService.fetchMe).mockResolvedValue(user());
    const store = useAuthenticationStore();

    await store.login({ email: "ana@mail.com", password: "x" });

    expect(store.isAuthenticated).toBe(true);
    expect(store.accessToken).toBe("access-1");
    expect(store.userInfo?.displayName).toBe("Ana");
    expect(saveRefreshToken).toHaveBeenCalledWith("refresh-1");
  });

  it("should create the account and then sign in with it when registering", async () => {
    vi.mocked(authService.register).mockResolvedValue(user());
    vi.mocked(authService.login).mockResolvedValue(session("1"));
    vi.mocked(authService.fetchMe).mockResolvedValue(user());
    const store = useAuthenticationStore();

    await store.register({ email: "ana@mail.com", password: "clave-segura-1", displayName: "Ana" });

    expect(authService.register).toHaveBeenCalledOnce();
    expect(authService.login).toHaveBeenCalledWith({
      email: "ana@mail.com",
      password: "clave-segura-1",
    });
    expect(store.isAuthenticated).toBe(true);
  });

  it("should share one rotation between concurrent refreshes, because the refresh token is single-use", async () => {
    saveRefreshToken("refresh-0");
    vi.mocked(authService.refresh).mockResolvedValue(session("1"));
    const store = useAuthenticationStore();

    const results = await Promise.all([
      store.refreshToken(),
      store.refreshToken(),
      store.refreshToken(),
    ]);

    expect(results).toEqual([true, true, true]);
    expect(authService.refresh).toHaveBeenCalledOnce();
    expect(authService.refresh).toHaveBeenCalledWith("refresh-0");
    expect(readRefreshToken()).toBe("refresh-1");
  });

  it("should answer false without calling the backend when there is no refresh token", async () => {
    const store = useAuthenticationStore();

    expect(await store.refreshToken()).toBe(false);
    expect(authService.refresh).not.toHaveBeenCalled();
  });

  it("should drop the session, without calling logout again, when the backend refuses the refresh", async () => {
    saveRefreshToken("refresh-0");
    vi.mocked(authService.refresh).mockRejectedValue(new Error("revoked"));
    const store = useAuthenticationStore();
    store.accessToken = "stale";

    expect(await store.refreshToken()).toBe(false);

    expect(store.isAuthenticated).toBe(false);
    expect(authService.logout).not.toHaveBeenCalled();
    expect(readRefreshToken()).toBeNull();
    expect(navigation.push).toHaveBeenCalledWith("/login");
  });

  it("should restore the session on load from the stored refresh token", async () => {
    saveRefreshToken("refresh-0");
    vi.mocked(authService.refresh).mockResolvedValue(session("1"));
    vi.mocked(authService.fetchMe).mockResolvedValue(user(["STUDENT", "CORRECTOR"]));
    const store = useAuthenticationStore();

    await store.verify();

    expect(store.isAuthenticated).toBe(true);
    expect(store.isStaff).toBe(true);
  });

  it("should leave an anonymous visitor alone on load", async () => {
    const store = useAuthenticationStore();

    await store.verify();

    expect(store.isAuthenticated).toBe(false);
    expect(authService.fetchMe).not.toHaveBeenCalled();
  });

  it("should revoke the session on the backend with the stored token and clear it locally when logging out", async () => {
    saveRefreshToken("refresh-0");
    vi.mocked(authService.logout).mockResolvedValue();
    const store = useAuthenticationStore();
    store.accessToken = "a";

    await store.logout();

    expect(authService.logout).toHaveBeenCalledWith("refresh-0");
    expect(store.isAuthenticated).toBe(false);
    expect(store.userInfo).toBeNull();
    expect(readRefreshToken()).toBeNull();
    expect(navigation.push).toHaveBeenCalledWith("/login");
  });

  it("should still sign out locally when the backend logout fails", async () => {
    saveRefreshToken("refresh-0");
    vi.mocked(authService.logout).mockRejectedValue(new Error("offline"));
    const store = useAuthenticationStore();
    store.accessToken = "a";

    await store.logout();

    expect(store.isAuthenticated).toBe(false);
  });

  it("should tell staff from students by role", () => {
    const store = useAuthenticationStore();

    store.userInfo = user(["STUDENT"]);
    expect(store.isStaff).toBe(false);
    store.userInfo = user(["STUDENT", "INSTRUCTOR"]);
    expect(store.isStaff).toBe(true);
    expect(store.isAdmin).toBe(false);
    store.userInfo = user(["ADMIN"]);
    expect(store.isAdmin).toBe(true);
  });
});
