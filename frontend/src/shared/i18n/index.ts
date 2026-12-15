import { createI18n } from "vue-i18n";

/**
 * Named datetime formats used through `d(value, key)`.
 *
 * An undeclared key makes `d` return an EMPTY STRING (only a console warning), so every key a template or a
 * transformer uses must be listed here for every locale; `index.spec.ts` checks them against the real instance.
 * The part order is the locale's own (`15/12/2026` in `es`, `12/15/2026` in `en`): that reordering is intended.
 */
export const datetimeFormats = {
  es: {
    short: { year: "numeric", month: "2-digit", day: "2-digit" },
    long: { year: "numeric", month: "long", day: "numeric" },
    time: { hour: "2-digit", minute: "2-digit", hour12: false },
    dateTime: { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit", hour12: false },
    weekday: { weekday: "long", day: "numeric", month: "long" },
  },
  en: {
    short: { year: "numeric", month: "2-digit", day: "2-digit" },
    long: { year: "numeric", month: "long", day: "numeric" },
    time: { hour: "2-digit", minute: "2-digit", hour12: true },
    dateTime: { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit", hour12: true },
    weekday: { weekday: "long", day: "numeric", month: "long" },
  },
} as Record<string, Record<string, Intl.DateTimeFormatOptions>>;

export const numberFormats = {
  es: {
    decimal: { style: "decimal", useGrouping: true },
    currency: { style: "currency", currency: "EUR" },
  },
  en: {
    decimal: { style: "decimal", useGrouping: true },
    currency: { style: "currency", currency: "EUR" },
  },
} as Record<string, Record<string, Intl.NumberFormatOptions>>;

export const i18n = createI18n({
  locale: "es",
  fallbackLocale: "en",
  // Composition mode: components use `useI18n()` / `$t`; everything outside a component goes through
  // the `i18nService` adapter, never this instance directly.
  legacy: false,
  globalInjection: true,
  messages: {},
  datetimeFormats,
  numberFormats,
});

type MessageModule = { default: Record<string, unknown> };

// One JSON per namespace and locale: `locales/es/corrections.json` becomes the `corrections.*` keys.
// Each domain owns its file, so adding a domain never edits a shared one.
const localeModules = import.meta.glob<MessageModule>("../locales/*/*.json");

/** Loads every namespace of `locale` into the i18n instance. */
export async function loadLocaleMessages(locale: string): Promise<void> {
  const messages: Record<string, unknown> = {};
  await Promise.all(
    Object.entries(localeModules)
      .filter(([path]) => path.includes(`/locales/${locale}/`))
      .map(async ([path, load]) => {
        const namespace = path.split("/").pop()!.replace(".json", "");
        messages[namespace] = (await load()).default;
      }),
  );
  i18n.global.setLocaleMessage(locale, messages);
}
