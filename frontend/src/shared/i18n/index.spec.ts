// @vitest-environment node
import { describe, expect, it } from "vitest";
import { createI18n } from "vue-i18n";
import { datetimeFormats, numberFormats } from "./index";
import { detectInitialLocale } from "./localePreference";

describe("i18n named formats", () => {
  const instance = createI18n({
    legacy: false,
    locale: "es",
    messages: {},
    datetimeFormats,
    numberFormats,
  });
  const date = new Date("2026-12-15T10:30:00Z");

  it.each(["es", "en"])(
    "should render every named datetime format as a non-empty string in %s",
    (locale) => {
      // An undeclared key renders "" with only a warning, so each declared key is exercised for real.
      for (const key of Object.keys(datetimeFormats[locale]!)) {
        expect(instance.global.d(date, key, locale), `${locale}.${key}`).not.toBe("");
      }
    },
  );

  it("should order a short date by the locale: day first in es, month first in en", () => {
    expect(instance.global.d(date, "short", "es")).toBe("15/12/2026");
    expect(instance.global.d(date, "short", "en")).toBe("12/15/2026");
  });

  it("should declare the same format keys in every locale", () => {
    expect(Object.keys(datetimeFormats.es!).sort()).toEqual(
      Object.keys(datetimeFormats.en!).sort(),
    );
  });
});

describe("detectInitialLocale", () => {
  it("should prefer the saved choice, then the browser language, then Spanish", () => {
    const store = new Map<string, string>();
    globalThis.localStorage = {
      getItem: (key: string) => store.get(key) ?? null,
      setItem: (key: string, value: string) => void store.set(key, value),
    } as Storage;
    Object.defineProperty(globalThis, "navigator", {
      value: { language: "en-GB" },
      configurable: true,
    });

    expect(detectInitialLocale()).toBe("en");

    store.set("pn.locale", "es");
    expect(detectInitialLocale()).toBe("es");

    store.clear();
    Object.defineProperty(globalThis, "navigator", {
      value: { language: "fr-FR" },
      configurable: true,
    });
    expect(detectInitialLocale()).toBe("es");
  });
});
