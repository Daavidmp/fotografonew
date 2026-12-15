# CLAUDE.md

Photography Now frontend: a Vue 3 SPA (Vite + Pinia + TypeScript) on the same converged architecture as `vision`
(`Music/vision`, read-only reference). The backend lives next to it (`photography-now-backend`, Spring Boot).

## Stack

Vite 8 · Vue 3.5 · TypeScript 6 (strict, `.ts`/`.vue` only) · Pinia 3 setup stores · vue-router 5 (history mode) ·
vue-i18n 11 (Composition) · Tailwind CSS 4 (own palette in `src/shared/styles/colors.css`) · Vitest 4 + `@vue/test-utils`
+ jsdom · oxlint, oxfmt, `vue-tsc -b`, dependency-cruiser, knip. pnpm 11 on Node 24. UI is our own kernel in
`src/shared/components` (no external UI library). Icons: `UiIcon` (closed set, add a name there before using it).

Dev: `pnpm dev` (port 5173) proxies `/api` and `/ws` to the backend on `localhost:8080`, so there is no CORS.
Gates: `pnpm gates` (lint, format, type-check, test, verify, arch, knip, build). A red gate is fixed, never baselined.

## Layers, one direction: `shared → domains → app`

- `src/shared/` is the kernel and never imports a domain or `app`.
- `src/domains/<kebab-domain>/` is a vertical module. **Another domain is imported only through its `index.ts`.**
  The domain graph is acyclic. A domain never imports `src/app/`.
- `src/app/` is the composition root (router, plugins, shell, bootstrap). It reads a domain's route record directly.

## A domain is split by KIND, one folder each

```
domains/corrections/
  index.ts                      the public API: only what ANOTHER domain consumes today (else `export {}`)
  corrections.routes.ts         exports `correctionsRoutes: RouteRecordRaw[]`, lazy page imports
  pages/        CorrectionsPage.vue          the views, `<Name>Page.vue`, imported only by the routes file
  components/   CorrectionCard.vue           `<Group><Purpose>.vue`, Group = domain stem (Correction*) or a subsystem
  composables/  useCorrectionRequest.ts      `use<X>.ts`: loading, cancellation and the catch live here
  stores/       corrections.store.ts         Pinia setup store, happy-path actions, no try/catch, no http
  services/     corrections.service.ts       the ONLY place that calls `apiService`; owns `<DOMAIN>_URLS`
  transformers/ corrections.transformer.ts   pure DTO -> view model, `i18n: I18nLike` as a parameter
  lib/                                       optional pure helpers
```

Specs sit next to what they test (`*.spec.ts`). Pure specs (transformer, service, store, guard) start with
`// @vitest-environment node`. Test names read `should <result> when <condition>`. `vi.clearAllMocks()` first in
`beforeEach`. Mock the module the code imports (the service), never `apiService`; another domain is stubbed at its barrel.

## Rules that the gates enforce (`pnpm verify`, `pnpm arch`, oxlint, knip)

1. `<script setup lang="ts">` for every component; typed `defineProps<{…}>()` + `withDefaults`; no Options API.
2. Only a service module imports the HTTP client (exception: `isRequestCancelled`). An `/api/...` literal lives only in a
   service, in `export const <DOMAIN>_URLS = { … } as const`. Services return the raw DTO and never import a store.
3. Stores: `defineStore("camelId", () => { … })`, state `ref`, getters `computed`, actions plain functions, no `this`.
   No loading flag or try/catch in a store; the composable (`useAsyncState` from `~/shared/composables/useAsyncState`)
   owns loading, cancellation and the catch. A store that caches reads for the app lifetime calls `useSessionReset(…)`.
4. Every payload goes through a transformer before it reaches a template; a template never calls one. A view model is
   derived in a `computed` from the raw data, so a language switch re-translates.
5. i18n: no hard-coded user text. Keys live in `src/shared/locales/{es,en}/<domain>.json` (file name = namespace, so
   `corrections.json` gives `corrections.*`); both languages, same keys. Components use `$t` / `useI18n({ useScope:
   "global" })`; stores and services use `~/shared/infrastructure/i18n`; transformers take `I18nLike`. Dates go through
   a named format (`d(value, "short" | "long" | "time" | "dateTime" | "weekday")`), never a hand-made mask.
6. Errors: the HTTP interceptor toasts by status with i18n keys. A form that shows its own error passes
   `skipFeedbackInterceptor: true` from the service call and renders `errorDetail(error)` / a status-keyed message
   (`~/shared/transformers/apiError.transformer`). Toasts use `~/shared/infrastructure/feedback` with an i18n key.
7. `data-testid` on every interactive element, every text and every container QA would query. Format
   `{view}--{location}--{name}-{suffix}` with suffix one of `-btn -input -select -tags -radio -check -switch -table
   -modal -search -txt -misc`. A shared component takes `testidPrefix` and appends its own suffix. A static testid is
   never inside a `v-for`: put the id in the name (`corrections--page--item-${id}-btn`).
8. Kernel components are `Ui*` (primitives), `Feature*` (composed patterns) or `Layout*`; a domain component never
   carries those prefixes. `The*` is app chrome, only in `src/app/components`. Reuse the kernel before writing a new one:
   `UiButton, UiIconButton, UiIcon, UiCard, UiBadge, UiAvatar, UiProgressBar, UiModal, UiInput, UiTextarea, UiSelect,
   UiField, UiSpinner, UiEmptyState, FeatureAsyncState, FeatureTabs, LayoutPage` under `shared/components/<concern>/`.
9. Colours only from the palette tokens (`bg-surface-card`, `text-text-secondary`, `bg-accent`…); no hex anywhere else.
   Mobile first: it must work at 375 px and use the room on desktop (`sm:`, `lg:`).
10. Guards: one `beforeEach`; routes declare `meta: { requiresAuth: true, layout: "app" }` (add `requiresStaff: true`
    for correctors/instructors/admins). No permission checks in `onMounted`.
11. Knip has no baseline: export only what something imports. `index.ts` exports only what another domain consumes.
12. A comment states a non-obvious why; no commented-out code; no `console.log`.
13. Colour, spacing and type follow the dark graphite + indigo design (see `src/shared/styles/colors.css`).

## Backend contract

JSON from `/api/...` exactly as the Spring controllers produce it (see `photography-now-backend/README.md` and the
`*Response` records under `src/main/java/com/photographynow/<context>/infrastructure/adapter/in/web`). Errors are
RFC 9457 `ProblemDetail` (`status`, `title`, `detail`). Dates are ISO-8601 strings. Ids are UUID strings.
Realtime chat: a WebSocket at `/ws/chat`; browsers authenticate by offering the subprotocols `["bearer", accessToken]`.

## Commits

One vertical per commit; messages in English.
