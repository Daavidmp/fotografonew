import { FEEDBACK, type FeedbackStatus } from "~/shared/constants/constants";

/**
 * Feedback adapter (infrastructure).
 *
 * Emits user feedback (toasts) through a dispatcher injected once at startup. The injection keeps this module
 * free of any store, so services and interceptors can use it without an import cycle.
 */
export interface FeedbackPayload {
  /** i18n key, never a literal string. */
  text: string;
  status: FeedbackStatus;
  /** vue-i18n interpolation values for `text`. */
  params?: Record<string, unknown>;
}

type FeedbackDispatch = (payload: FeedbackPayload) => void;

let dispatch: FeedbackDispatch | null = null;

/** Wires the dispatcher. Called once by `app/main.ts`. */
export function useDispatcher(fn: FeedbackDispatch): void {
  dispatch = fn;
}

/** @public The success toast of the feedback API (see CLAUDE.md, rule 6). */
export function ok(text: string, params?: Record<string, unknown>): void {
  dispatch?.({ text, status: FEEDBACK.OK, params });
}

/** @public The warning toast of the feedback API (see CLAUDE.md, rule 6). */
export function warning(text: string, params?: Record<string, unknown>): void {
  dispatch?.({ text, status: FEEDBACK.ALERT, params });
}

export function error(text: string, params?: Record<string, unknown>): void {
  dispatch?.({ text, status: FEEDBACK.ERROR, params });
}
