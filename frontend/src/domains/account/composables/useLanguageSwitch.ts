import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { loadLocaleMessages } from "~/shared/i18n";
import {
  AVAILABLE_LOCALES,
  persistLocale,
  type SupportedLocale,
} from "~/shared/i18n/localePreference";
import * as i18nService from "~/shared/infrastructure/i18n";

/** The language choices and the switch: load the messages, apply the locale, remember it for the next visit. */
export function useLanguageSwitch() {
  const { locale, t } = useI18n({ useScope: "global" });

  const options = computed<OptionsCollection>(() =>
    AVAILABLE_LOCALES.map((code) => ({ id: code, label: t(`account.languages.${code}`) })),
  );

  async function switchTo(code: string): Promise<void> {
    await loadLocaleMessages(code);
    i18nService.setLocale(code);
    persistLocale(code as SupportedLocale);
  }

  return { locale, options, switchTo };
}
