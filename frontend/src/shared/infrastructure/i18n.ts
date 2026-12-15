/**
 * i18n adapter (infrastructure).
 *
 * Thin access to the active vue-i18n instance, wired once at startup by `app/main.ts`, so that stores,
 * services and guards can translate without importing the instance.
 */

/** What the adapter needs from the wired Composer, on top of the minimal `I18nLike`. */
type WiredI18n = I18nLike & { locale: { value: string } };

let i18n: WiredI18n | null = null;

/** Wires the vue-i18n instance. Called once by `app/main.ts`. */
export function useI18n(instance: WiredI18n): void {
  i18n = instance;
}

/**
 * Translates `key`; before the wiring (or for an unknown key) vue-i18n hands the key back.
 * @public The translation entry point for stores, services and guards (see CLAUDE.md, rule 5).
 */
export function t(key: string, named?: Record<string, unknown>, choice?: number): string {
  if (!i18n) return key;
  return i18n.t(key, named, choice);
}

/**
 * Whether a translation exists for `key`.
 * @public Lets a store or service fall back when a backend code has no translation.
 */
export function te(key: string): boolean {
  return i18n ? i18n.te(key) : false;
}

/**
 * Active locale code.
 * @public Read side of `setLocale`: how a spec observes a switch.
 */
export function getLocale(): string {
  return i18n ? i18n.locale.value : "es";
}

/** Switches the active locale and the `lang` of the document. */
export function setLocale(code: string): void {
  if (i18n) i18n.locale.value = code;
  if (typeof document !== "undefined") document.documentElement.lang = code;
}
