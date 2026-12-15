/**
 * fetch-based HTTP client. Every backend call goes through the `apiService` singleton, and only a service
 * module imports it (a store or component that needs data calls a service).
 *
 * Interceptors are registered once in `app/plugins/interceptors.ts`:
 *  - `onRequest`  may change the config (the session header goes here);
 *  - `onResponse` may change a successful response;
 *  - `onRecover`  may rescue a failed request by returning a real replayed response (session refresh);
 *  - `onError`    runs when nothing recovered it and ALWAYS ends in a rejection.
 */

import { backendUrl } from "~/shared/infrastructure/backendOrigin";

export interface RequestConfig {
  /** Relative to `baseURL`, e.g. `/api/photos`. */
  url: string;
  method?: string;
  /** Query string; an array value repeats the key and `undefined`/`null` are skipped. */
  params?: Record<string, unknown>;
  /** Body: JSON-encoded, except `FormData` which goes as multipart. */
  data?: unknown;
  headers?: Record<string, string>;
  signal?: AbortSignal | null;
  /** Milliseconds; falls back to the instance default. */
  timeout?: number;
  /** Lets one call site opt out of the error interceptor's toast (a form that shows the error inline). */
  skipFeedbackInterceptor?: boolean | ((error: ApiError) => boolean);
  /** How many times the request has been replayed after a session refresh. */
  retryNumber?: number;
}

export interface ApiResponse<T = unknown> {
  data: T;
  status: number;
  headers: Record<string, string>;
  config: RequestConfig;
}

/** An `Error` carrying the request that produced it; `response` is absent for a network error or a cancellation. */
export type ApiError = Error & { response?: ApiResponse; config?: RequestConfig; code?: string };

export interface Interceptor {
  onRequest?: (config: RequestConfig) => RequestConfig | Promise<RequestConfig>;
  onResponse?: (response: ApiResponse) => ApiResponse | Promise<ApiResponse>;
  onRecover?: (error: ApiError) => Promise<ApiResponse | undefined>;
  onError?: (error: ApiError) => void | Promise<void>;
}

const DEFAULT_TIMEOUT_MS = 30_000;
const JSON_CONTENT_TYPE = "application/json";
const NO_CONTENT = 204;

export class ApiService {
  private interceptors: Interceptor[] = [];

  /** Registers an interceptor and returns the function that unregisters it. */
  subscribe(interceptor: Interceptor): () => void {
    this.interceptors.push(interceptor);
    return () => {
      this.interceptors = this.interceptors.filter((candidate) => candidate !== interceptor);
    };
  }

  /** Whether an error comes from a request cancelled with `AbortController.abort()`. */
  isCancel(error: unknown): boolean {
    return error instanceof Error && error.name === "AbortError";
  }

  get<T>(url: string, config: Omit<RequestConfig, "url" | "method" | "data"> = {}) {
    return this.request<T>({ ...config, url, method: "GET" });
  }

  post<T>(
    url: string,
    data?: unknown,
    config: Omit<RequestConfig, "url" | "method" | "data"> = {},
  ) {
    return this.request<T>({ ...config, url, method: "POST", data });
  }

  put<T>(url: string, data?: unknown, config: Omit<RequestConfig, "url" | "method" | "data"> = {}) {
    return this.request<T>({ ...config, url, method: "PUT", data });
  }

  patch<T>(
    url: string,
    data?: unknown,
    config: Omit<RequestConfig, "url" | "method" | "data"> = {},
  ) {
    return this.request<T>({ ...config, url, method: "PATCH", data });
  }

  delete<T>(url: string, config: Omit<RequestConfig, "url" | "method"> = {}) {
    return this.request<T>({ ...config, url, method: "DELETE" });
  }

  async request<T>(config: RequestConfig): Promise<ApiResponse<T>> {
    const prepared = await this.processRequest(config);
    try {
      const response = await this.send<T>(prepared);
      return (await this.processResponse(response)) as ApiResponse<T>;
    } catch (thrown) {
      const error = thrown as ApiError;
      error.config ??= prepared;
      const recovered = await this.recover(error);
      if (recovered) return recovered as ApiResponse<T>;
      await this.fail(error);
      throw error;
    }
  }

  private async processRequest(config: RequestConfig): Promise<RequestConfig> {
    let current = { ...config };
    for (const interceptor of this.interceptors) {
      if (interceptor.onRequest) current = await interceptor.onRequest(current);
    }
    return current;
  }

  private async processResponse(response: ApiResponse): Promise<ApiResponse> {
    let current = response;
    for (const interceptor of this.interceptors) {
      if (interceptor.onResponse) current = await interceptor.onResponse(current);
    }
    return current;
  }

  private async recover(error: ApiError): Promise<ApiResponse | undefined> {
    for (const interceptor of this.interceptors) {
      const recovered = await interceptor.onRecover?.(error);
      if (recovered) return recovered;
    }
    return undefined;
  }

  /** Runs every `onError`; an interceptor that wants to stop the chain throws. */
  private async fail(error: ApiError): Promise<void> {
    for (const interceptor of this.interceptors) {
      await interceptor.onError?.(error);
    }
  }

  private async send<T>(config: RequestConfig): Promise<ApiResponse<T>> {
    const headers: Record<string, string> = { ...config.headers };
    const isForm = typeof FormData !== "undefined" && config.data instanceof FormData;
    const hasJsonBody = config.data !== undefined && !isForm;
    if (hasJsonBody) headers["Content-Type"] = JSON_CONTENT_TYPE;

    const timeout = AbortSignal.timeout(config.timeout ?? DEFAULT_TIMEOUT_MS);
    const signal = config.signal ? AbortSignal.any([config.signal, timeout]) : timeout;

    let response: Response;
    try {
      response = await fetch(buildUrl(config.url, config.params), {
        method: config.method ?? "GET",
        headers,
        body: hasJsonBody
          ? JSON.stringify(config.data)
          : isForm
            ? (config.data as FormData)
            : undefined,
        signal,
      });
    } catch (cause) {
      // An abort the caller asked for keeps its name; a timeout or a dead network is a plain network error.
      if (config.signal?.aborted) throw cause;
      throw networkError(cause, config);
    }

    const result: ApiResponse<T> = {
      data: (await parseBody(response)) as T,
      status: response.status,
      headers: Object.fromEntries(response.headers.entries()),
      config,
    };
    if (!response.ok) {
      const error: ApiError = new Error(`Request failed with status ${response.status}`);
      error.response = result;
      error.config = config;
      throw error;
    }
    return result;
  }
}

function buildUrl(path: string, params?: Record<string, unknown>): string {
  const url = backendUrl(path);
  if (!params) return url;
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null) continue;
    for (const item of Array.isArray(value) ? value : [value]) query.append(key, String(item));
  }
  const serialised = query.toString();
  return serialised ? `${url}?${serialised}` : url;
}

async function parseBody(response: Response): Promise<unknown> {
  if (response.status === NO_CONTENT) return undefined;
  const isJson = response.headers.get("content-type")?.includes("json");
  if (!isJson) return undefined;
  return response.json().catch(() => undefined);
}

function networkError(cause: unknown, config: RequestConfig): ApiError {
  const error: ApiError = new Error("Network error", { cause });
  error.code = "ERR_NETWORK";
  error.config = config;
  return error;
}

export const apiService = new ApiService();

/** For a caller that races requests and must not treat a cancellation as a failure. */
export function isRequestCancelled(error: unknown): boolean {
  return apiService.isCancel(error);
}
