/**
 * Reads what the backend says about a failed request (RFC 9457 `ProblemDetail`). Pure and framework-free: it
 * takes the unknown error a `catch` hands over, so a store or composable needs no import from the HTTP client.
 */
interface ProblemShape {
  response?: { status?: number; data?: { detail?: string; title?: string } };
}

/** HTTP status of a failed request, or `null` for a network error or a cancellation. */
export function errorStatus(error: unknown): number | null {
  return (error as ProblemShape | null)?.response?.status ?? null;
}

/**
 * The backend's own explanation (Spanish, written for the person), for an inline form error.
 * Never put it in a toast: the interceptor owns toasts and speaks in i18n keys.
 */
export function errorDetail(error: unknown): string | null {
  const data = (error as ProblemShape | null)?.response?.data;
  return data?.detail ?? data?.title ?? null;
}
