/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Backend origin when the web is published apart from it (Netlify); unset in development. */
  readonly VITE_API_URL?: string;
}
