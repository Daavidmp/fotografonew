const LOCALE_KEY = "pn.locale";
const SUPPORTED_LOCALES = ["es", "en"] as const;

export type SupportedLocale = (typeof SUPPORTED_LOCALES)[number];

function isSupported(code: string | null): code is SupportedLocale {
  return SUPPORTED_LOCALES.some((locale) => locale === code);
}

/** The saved choice, else the browser's language, else Spanish. */
export function detectInitialLocale(): SupportedLocale {
  const saved = localStorage.getItem(LOCALE_KEY);
  if (isSupported(saved)) return saved;
  return navigator.language.toLowerCase().startsWith("en") ? "en" : "es";
}

export function persistLocale(locale: SupportedLocale): void {
  localStorage.setItem(LOCALE_KEY, locale);
}

export const AVAILABLE_LOCALES: readonly SupportedLocale[] = SUPPORTED_LOCALES;
