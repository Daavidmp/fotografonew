const THEME_KEY = "pn.theme";
const SUPPORTED_THEMES = ["dark", "light"] as const;

/** `dark` is the dark blue look, `light` the white one. */
export type AppTheme = (typeof SUPPORTED_THEMES)[number];

export const AVAILABLE_THEMES: readonly AppTheme[] = SUPPORTED_THEMES;

function isSupported(value: string | null): value is AppTheme {
  return SUPPORTED_THEMES.some((theme) => theme === value);
}

/** The saved choice, else dark blue (the app's own look). */
export function savedTheme(): AppTheme {
  const saved = localStorage.getItem(THEME_KEY);
  return isSupported(saved) ? saved : "dark";
}

/**
 * Puts the theme on `<html data-theme>`, which switches the palette tokens in `colors.css`, and paints the phone's
 * status bar with the new page colour.
 */
export function applyTheme(theme: AppTheme): void {
  const root = document.documentElement;
  root.dataset.theme = theme;
  const page = getComputedStyle(root).getPropertyValue("--color-surface-page").trim();
  if (page) document.querySelector('meta[name="theme-color"]')?.setAttribute("content", page);
}

export function persistTheme(theme: AppTheme): void {
  localStorage.setItem(THEME_KEY, theme);
}
