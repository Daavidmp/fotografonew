import { createApp } from "vue";
import { createPinia } from "pinia";
import "~/shared/styles/index.css";

import App from "~/app/App.vue";
import router from "~/app/router";
import { registerInterceptors } from "~/app/plugins/interceptors";
import { i18n, loadLocaleMessages } from "~/shared/i18n";
import { detectInitialLocale } from "~/shared/i18n/localePreference";
import { useDispatcher } from "~/shared/infrastructure/feedback";
import { setLocale, useI18n } from "~/shared/infrastructure/i18n";
import { lockViewportZoom } from "~/shared/infrastructure/fixedViewport";
import { applyTheme, savedTheme } from "~/shared/infrastructure/theme";
import { listenForInstallPrompt } from "~/shared/infrastructure/installPrompt";
import { useRouter as useNavigationRouter } from "~/shared/infrastructure/navigation";
import { useApplicationStore } from "~/shared/stores/application";
import { useAuthenticationStore } from "~/shared/stores/authentication";

async function bootstrap(): Promise<void> {
  applyTheme(savedTheme());
  lockViewportZoom();
  listenForInstallPrompt();
  // The locale is loaded before mounting so the first render already has its texts, and set on the instance right
  // away: `verify()` below may already translate feedback through the i18n adapter.
  const initialLocale = detectInitialLocale();
  await loadLocaleMessages(initialLocale);
  i18n.global.locale.value = initialLocale;

  const pinia = createPinia();
  const app = createApp(App);
  // The router is intentionally NOT installed yet: see below.
  app.use(pinia).use(i18n);

  // Infrastructure adapters: stores and interceptors reach i18n, navigation and toasts through them.
  useI18n(i18n.global);
  setLocale(initialLocale);
  useNavigationRouter(router);
  useDispatcher((feedback) => useApplicationStore().addFeedback(feedback));

  registerInterceptors();

  // The session is restored BEFORE the router is installed. vue-router starts the initial navigation inside
  // `install()`; installed earlier, the guard could run before `verify()` resolves, see an anonymous visitor and
  // bounce a signed-in person to /login on every page reload.
  await useAuthenticationStore().verify();

  app.use(router);
  app.mount("#app");
}

bootstrap().catch((error) => {
  console.error("Bootstrap failed", error);
});
