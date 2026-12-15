/**
 * Where the backend lives. Empty (development, and any deploy that serves the API on the same host) means the
 * page's own origin; a web published apart from the backend, e.g. on Netlify, sets `VITE_API_URL` at build time.
 */
const ORIGIN = (import.meta.env.VITE_API_URL ?? "").replace(/\/+$/, "");

/** Prefixes a request path with the backend origin, or leaves it as is when the API shares the page's origin. */
export function backendUrl(path: string): string {
  return `${ORIGIN}${path}`;
}

/** The same address for a WebSocket: `ws(s)://` on the backend's host. */
export function backendSocketUrl(path: string): string {
  const base = ORIGIN || `${location.protocol}//${location.host}`;
  return `${base.replace(/^http/, "ws")}${path}`;
}
