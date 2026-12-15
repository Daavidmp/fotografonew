import "vue-router";

declare module "vue-router" {
  /** The whole route-meta vocabulary: a guard never reads a flag no route declares. */
  interface RouteMeta {
    /** Needs a session; anonymous visitors are sent to /login. */
    requiresAuth?: boolean;
    /** Only for anonymous visitors (login, register); a signed-in one is sent home. */
    requiresUnauth?: boolean;
    /** Needs corrector, instructor or admin; students are sent home. */
    requiresStaff?: boolean;
    /** Which shell paints the page: the signed-in app or the bare auth screen. */
    layout?: "app" | "auth";
  }
}
