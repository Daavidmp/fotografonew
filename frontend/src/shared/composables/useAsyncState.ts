import { ref, type Ref } from "vue";
import { isRequestCancelled } from "~/shared/services/httpClient";

/**
 * Owns the loading flag, the error and the catch of one async operation (a store action or a service call), so
 * the store stays happy-path and the component only renders `isLoading` / `error` / `data`.
 *
 * Calls overlap safely: only the latest call writes state, so a slow earlier response never overwrites a newer one.
 * A cancellation is not a failure: no error state, and the loading flag still resets.
 */
export function useAsyncState<T, Args extends unknown[]>(run: (...args: Args) => Promise<T>) {
  const data = ref<T | null>(null) as Ref<T | null>;
  const error = ref<unknown>(null);
  const isLoading = ref(false);
  let latestCall = 0;

  /** Resolves to the result, or `undefined` when it failed or was cancelled (see `error`). */
  async function execute(...args: Args): Promise<T | undefined> {
    const thisCall = ++latestCall;
    isLoading.value = true;
    error.value = null;
    try {
      const result = await run(...args);
      if (thisCall === latestCall) data.value = result;
      return result;
    } catch (failure) {
      if (!isRequestCancelled(failure) && thisCall === latestCall) {
        error.value = failure;
        console.error(failure);
      }
      return undefined;
    } finally {
      if (thisCall === latestCall) isLoading.value = false;
    }
  }

  return { data, error, isLoading, execute };
}
