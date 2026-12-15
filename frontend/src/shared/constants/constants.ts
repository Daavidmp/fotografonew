/** Severity of a toast. */
export const FEEDBACK = {
  OK: "ok",
  ALERT: "alert",
  ERROR: "error",
} as const;

export type FeedbackStatus = (typeof FEEDBACK)[keyof typeof FEEDBACK];

/** Roles the backend puts in the token's `roles` claim. */
export const ROLE = {
  STUDENT: "STUDENT",
  CORRECTOR: "CORRECTOR",
  INSTRUCTOR: "INSTRUCTOR",
  ADMIN: "ADMIN",
} as const;

export type Role = (typeof ROLE)[keyof typeof ROLE];

/** How long a toast stays on screen. */
export const TOAST_DURATION_MS = 5000;
