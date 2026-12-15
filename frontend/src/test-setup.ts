import { config, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import { h } from "vue";
import { createI18n } from "vue-i18n";
import { datetimeFormats, numberFormats } from "~/shared/i18n";

// The real Spanish messages, loaded eagerly: a spec that renders `$t(key)` asserts real texts, not keys.
const spanish: Record<string, unknown> = {};
const modules = import.meta.glob<{ default: Record<string, unknown> }>(
  "./shared/locales/es/*.json",
  { eager: true },
);
for (const [path, module] of Object.entries(modules)) {
  spanish[path.split("/").pop()!.replace(".json", "")] = module.default;
}

export const testI18n = createI18n({
  legacy: false,
  globalInjection: true,
  locale: "es",
  fallbackLocale: "es",
  messages: {},
  datetimeFormats,
  numberFormats,
});
testI18n.global.setLocaleMessage("es", spanish);

/**
 * Runs a composable inside a component's setup, with a fresh Pinia and the test i18n, so `useI18n()` and stores work.
 * @public Spec helper: specs are not consumers for knip, so the export is declared on purpose.
 */
export function mountComposable<T>(composable: () => T): { result: T; unmount: () => void } {
  let result!: T;
  const wrapper = mount(
    {
      setup() {
        result = composable();
        return () => h("div");
      },
    },
    { global: { plugins: [createPinia()] } },
  );
  return { result, unmount: () => wrapper.unmount() };
}

config.global.plugins = [testI18n];
// RouterLink is mounted in many components; specs that care about navigation install a real router themselves.
config.global.stubs = {
  RouterLink: { props: ["to"], template: '<a :href="String(to)"><slot /></a>' },
};
