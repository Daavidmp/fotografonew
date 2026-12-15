// Public API of the `auth` domain. Its pages are reached only through `auth.routes.ts`, and the session itself
// lives in the kernel's `authentication` store, so no other domain consumes anything from here today.
// `export {}` keeps the barrel a declared surface rather than an empty file.
export {};
