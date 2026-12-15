import { computed, ref, type Ref } from "vue";
import { useSessionReset } from "~/shared/composables/useSessionReset";

/**
 * One remote catalogue a domain publishes to other domains' forms and filters: read once, shared by every caller,
 * dropped when the session ends. Call it from a store's setup so the session watcher lives in the store's scope.
 */
export function useCachedCatalogue<T>(
  read: () => Promise<T[]>,
  map: (raw: T[]) => OptionsCollection,
) {
  const options: Ref<OptionsCollection | null> = ref(null);

  /** Empty until the first read resolves, never `undefined`. */
  const get = computed(() => options.value ?? []);

  async function ensure(): Promise<void> {
    if (options.value) return;
    options.value = map(await read());
  }

  /** For a mutation that makes the catalogue stale; the next `ensure` reads again. */
  function invalidate(): void {
    options.value = null;
  }

  useSessionReset(invalidate);

  return { get, ensure, invalidate };
}
