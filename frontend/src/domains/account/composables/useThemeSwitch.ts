import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import {
  applyTheme,
  AVAILABLE_THEMES,
  persistTheme,
  savedTheme,
  type AppTheme,
} from "~/shared/infrastructure/theme";

/** The colour choices (dark blue or white) and the switch: apply it now and remember it for the next visit. */
export function useThemeSwitch() {
  const { t } = useI18n({ useScope: "global" });
  const theme = ref<AppTheme>(savedTheme());

  const options = computed<OptionsCollection>(() =>
    AVAILABLE_THEMES.map((code) => ({ id: code, label: t(`account.themes.${code}`) })),
  );

  function switchTo(code: string): void {
    const next = AVAILABLE_THEMES.find((candidate) => candidate === code);
    if (!next) return;
    theme.value = next;
    applyTheme(next);
    persistTheme(next);
  }

  return { theme, options, switchTo };
}
