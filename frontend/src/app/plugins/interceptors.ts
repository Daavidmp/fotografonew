import * as feedbackService from "~/shared/infrastructure/feedback";
import { apiService } from "~/shared/services/httpClient";
import type { ApiError, Interceptor } from "~/shared/services/httpClient";
import { useAuthenticationStore } from "~/shared/stores/authentication";

/** A request is replayed at most once, so a persistent 401 cannot loop. */
const MAX_RETRY_NUMBER = 1;

const AUTH_ENDPOINTS_PREFIX = "/api/auth/";

/** Toast text per HTTP status. 401 and gateway errors are deliberately absent: they are handled without a toast. */
const STATUS_FEEDBACK: Record<number, string> = {
  400: "generic.errors.badRequest",
  402: "generic.errors.paymentRequired",
  403: "generic.errors.forbidden",
  404: "generic.errors.notFound",
  409: "generic.errors.conflict",
  413: "generic.errors.tooLarge",
  415: "generic.errors.unsupported",
  422: "generic.errors.unprocessable",
  429: "generic.errors.tooManyRequests",
};

const UNKNOWN_ERROR_FEEDBACK = "generic.errors.unknown";
const TRANSIENT_GATEWAY_STATUSES = [502, 503, 504];

function isAuthEndpoint(url: string | undefined): boolean {
  return (url ?? "").startsWith(AUTH_ENDPOINTS_PREFIX);
}

/** Puts the access token on every request except the auth endpoints, which carry their own credentials. */
export function createAuthHeaderInterceptor(): Interceptor {
  return {
    onRequest(config) {
      const { accessToken } = useAuthenticationStore();
      if (!accessToken || isAuthEndpoint(config.url)) return config;
      return { ...config, headers: { ...config.headers, Authorization: `Bearer ${accessToken}` } };
    },
  };
}

/**
 * Silent session refresh: on a 401 it rotates the session and replays the original request once. Registered as
 * `onRecover`, which runs before `onError`, so a recovered request never toasts nor logs out.
 */
export function createAuthRefreshInterceptor(): Interceptor {
  return {
    async onRecover(error: ApiError) {
      const { config } = error;
      if (error.response?.status !== 401 || !config) return undefined;
      if (isAuthEndpoint(config.url)) return undefined;

      const retryNumber = config.retryNumber ?? 0;
      if (retryNumber >= MAX_RETRY_NUMBER) return undefined;

      const authentication = useAuthenticationStore();
      // Nothing to refresh without a session: the 401 is the honest answer.
      if (!authentication.isAuthenticated) return undefined;
      if (!(await authentication.refreshToken())) return undefined;

      return apiService.request({ ...config, retryNumber: retryNumber + 1 });
    },
  };
}

function shouldSkipFeedback(error: ApiError): boolean {
  const skip = error.config?.skipFeedbackInterceptor;
  return typeof skip === "function" ? skip(error) : Boolean(skip);
}

/**
 * HTTP error policy. It informs the user; the composable that made the call recovers the UI.
 *  - network error and gateway errors: rethrown silently (the view shows its own retry);
 *  - 401 that the refresh could not recover: the session is gone, log out without a toast;
 *  - anything else: one toast with an i18n key (never the backend's text).
 */
export function createErrorInterceptor(): Interceptor {
  return {
    async onError(error: ApiError) {
      const status = error.response?.status;
      if (status === undefined || TRANSIENT_GATEWAY_STATUSES.includes(status)) return;

      if (status === 401) {
        const authentication = useAuthenticationStore();
        // The guard on `isAuthenticated` prevents a logout loop from a stale token.
        if (authentication.isAuthenticated && !isAuthEndpoint(error.config?.url)) {
          await authentication.logout({ withoutRest: true });
        }
        return;
      }
      if (!shouldSkipFeedback(error)) {
        feedbackService.error(STATUS_FEEDBACK[status] ?? UNKNOWN_ERROR_FEEDBACK);
      }
    },
  };
}

export function registerInterceptors(): void {
  apiService.subscribe(createAuthHeaderInterceptor());
  apiService.subscribe(createAuthRefreshInterceptor());
  apiService.subscribe(createErrorInterceptor());
}
