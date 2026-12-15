import { readonly, ref } from "vue";

/** Chromium's install event; not in the DOM typings yet. */
interface InstallPromptEvent extends Event {
  prompt(): Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed" }>;
}

/**
 * - `ready`: the browser offers its own install dialog (Chrome, Edge, Android).
 * - `manual`: installable only by hand, from the share menu (Safari on iPhone and iPad).
 * - `installed`: already running as the installed app, or nothing to offer.
 */
type InstallState = "ready" | "manual" | "installed";

const state = ref<InstallState>("installed");
let deferred: InstallPromptEvent | null = null;

function isStandalone(): boolean {
  return (
    window.matchMedia?.("(display-mode: standalone)").matches ||
    (navigator as Navigator & { standalone?: boolean }).standalone === true
  );
}

/**
 * Called once at startup: the browser fires its install event early, often before any page that shows the
 * button has mounted, so it is caught here and kept for later.
 */
export function listenForInstallPrompt(): void {
  if (isStandalone()) return;
  if (/iphone|ipad|ipod/i.test(navigator.userAgent)) state.value = "manual";
  window.addEventListener("beforeinstallprompt", (event) => {
    event.preventDefault();
    deferred = event as InstallPromptEvent;
    state.value = "ready";
  });
  window.addEventListener("appinstalled", () => {
    deferred = null;
    state.value = "installed";
  });
}

export const installState = readonly(state);

/** Opens the browser's own install dialog; resolves once the person has answered it. */
export async function promptInstall(): Promise<void> {
  if (!deferred) return;
  const event = deferred;
  deferred = null;
  await event.prompt();
  const { outcome } = await event.userChoice;
  state.value = outcome === "accepted" ? "installed" : "ready";
  if (outcome !== "accepted") deferred = event;
}
