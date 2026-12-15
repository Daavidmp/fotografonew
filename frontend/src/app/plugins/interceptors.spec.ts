// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as feedbackService from "~/shared/infrastructure/feedback";
import { apiService, type ApiError } from "~/shared/services/httpClient";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import {
  createAuthHeaderInterceptor,
  createAuthRefreshInterceptor,
  createErrorInterceptor,
} from "./interceptors";

vi.mock("~/shared/infrastructure/feedback", () => ({
  error: vi.fn(),
  ok: vi.fn(),
  warning: vi.fn(),
}));
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/shared/infrastructure/tokenStorage", () => ({
  readRefreshToken: vi.fn(() => null),
  saveRefreshToken: vi.fn(),
  clearRefreshToken: vi.fn(),
}));

function failure(
  status: number,
  url = "/api/things",
  extra: Partial<ApiError["config"]> = {},
): ApiError {
  const config = { url, ...extra };
  const error: ApiError = new Error(`status ${status}`);
  error.config = config;
  error.response = { data: {}, status, headers: {}, config };
  return error;
}

describe("interceptors", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  describe("auth header", () => {
    it("should add the bearer token to a request when there is a session", async () => {
      useAuthenticationStore().accessToken = "tok";

      const config = await createAuthHeaderInterceptor().onRequest!({ url: "/api/things" });

      expect(config.headers).toEqual({ Authorization: "Bearer tok" });
    });

    it("should leave the auth endpoints and anonymous requests untouched", async () => {
      const interceptor = createAuthHeaderInterceptor();
      useAuthenticationStore().accessToken = "tok";

      expect((await interceptor.onRequest!({ url: "/api/auth/login" })).headers).toBeUndefined();

      useAuthenticationStore().accessToken = null;
      expect((await interceptor.onRequest!({ url: "/api/things" })).headers).toBeUndefined();
    });
  });

  describe("session refresh", () => {
    it("should rotate the session and replay the request once on a 401", async () => {
      const store = useAuthenticationStore();
      store.accessToken = "old";
      vi.spyOn(store, "refreshToken").mockResolvedValue(true);
      const replayed = { data: "ok", status: 200, headers: {}, config: { url: "/api/things" } };
      const request = vi.spyOn(apiService, "request").mockResolvedValue(replayed);

      const result = await createAuthRefreshInterceptor().onRecover!(failure(401));

      expect(result).toBe(replayed);
      expect(request).toHaveBeenCalledWith(
        expect.objectContaining({ url: "/api/things", retryNumber: 1 }),
      );
    });

    it("should not try again when the request was already replayed, so a persistent 401 cannot loop", async () => {
      const store = useAuthenticationStore();
      store.accessToken = "old";
      const refresh = vi.spyOn(store, "refreshToken");

      expect(
        await createAuthRefreshInterceptor().onRecover!(
          failure(401, "/api/things", { retryNumber: 1 }),
        ),
      ).toBeUndefined();
      expect(refresh).not.toHaveBeenCalled();
    });

    it("should ignore other statuses, the auth endpoints and visitors with no session", async () => {
      const interceptor = createAuthRefreshInterceptor();
      useAuthenticationStore().accessToken = "old";

      expect(await interceptor.onRecover!(failure(500))).toBeUndefined();
      expect(await interceptor.onRecover!(failure(401, "/api/auth/refresh"))).toBeUndefined();

      useAuthenticationStore().accessToken = null;
      expect(await interceptor.onRecover!(failure(401))).toBeUndefined();
    });

    it("should give up when the rotation fails", async () => {
      const store = useAuthenticationStore();
      store.accessToken = "old";
      vi.spyOn(store, "refreshToken").mockResolvedValue(false);

      expect(await createAuthRefreshInterceptor().onRecover!(failure(401))).toBeUndefined();
    });
  });

  describe("error policy", () => {
    it.each([
      [400, "generic.errors.badRequest"],
      [402, "generic.errors.paymentRequired"],
      [403, "generic.errors.forbidden"],
      [404, "generic.errors.notFound"],
      [409, "generic.errors.conflict"],
      [413, "generic.errors.tooLarge"],
      [415, "generic.errors.unsupported"],
      [422, "generic.errors.unprocessable"],
      [429, "generic.errors.tooManyRequests"],
      [500, "generic.errors.unknown"],
    ])("should toast an i18n key for a %i", async (status, key) => {
      await createErrorInterceptor().onError!(failure(status));

      expect(feedbackService.error).toHaveBeenCalledWith(key);
    });

    it("should stay silent for a network error and for gateway errors", async () => {
      const interceptor = createErrorInterceptor();

      await interceptor.onError!(new Error("offline") as ApiError);
      await interceptor.onError!(failure(502));
      await interceptor.onError!(failure(504));

      expect(feedbackService.error).not.toHaveBeenCalled();
    });

    it("should log out without a toast on a 401 the refresh could not recover", async () => {
      const store = useAuthenticationStore();
      store.accessToken = "old";
      const logout = vi.spyOn(store, "logout").mockResolvedValue();

      await createErrorInterceptor().onError!(failure(401));

      expect(logout).toHaveBeenCalledWith({ withoutRest: true });
      expect(feedbackService.error).not.toHaveBeenCalled();
    });

    it("should not log out for a 401 from the auth endpoints or when already signed out", async () => {
      const store = useAuthenticationStore();
      const logout = vi.spyOn(store, "logout").mockResolvedValue();
      const interceptor = createErrorInterceptor();

      store.accessToken = "old";
      await interceptor.onError!(failure(401, "/api/auth/login"));
      store.accessToken = null;
      await interceptor.onError!(failure(401));

      expect(logout).not.toHaveBeenCalled();
    });

    it("should honour a call site that opts out of the toast, statically or by function", async () => {
      const interceptor = createErrorInterceptor();

      await interceptor.onError!(failure(409, "/api/things", { skipFeedbackInterceptor: true }));
      await interceptor.onError!(
        failure(409, "/api/things", {
          skipFeedbackInterceptor: (error) => error.response?.status === 409,
        }),
      );

      expect(feedbackService.error).not.toHaveBeenCalled();
    });
  });
});
