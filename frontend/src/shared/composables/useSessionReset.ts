import { watch } from "vue";
import { useAuthenticationStore } from "~/shared/stores/authentication";

/**
 * Runs `reset` when the session ends.
 *
 * `logout()` clears no domain state (the kernel must not import a domain), so a store that caches a read for the whole
 * app lifetime drops it itself: the next person may not be allowed to see the same data.
 *
 * Call it from a store's setup so the watcher lives exactly as long as the cache it guards.
 */
export function useSessionReset(reset: () => void): void {
  watch(
    () => useAuthenticationStore().userInfo,
    (user) => {
      if (!user) reset();
    },
  );
}
