// @vitest-environment node
import { describe, expect, it, vi } from "vitest";
import { useAsyncState } from "./useAsyncState";

vi.mock("~/shared/services/httpClient", () => ({
  isRequestCancelled: (error: unknown) => error instanceof Error && error.name === "AbortError",
}));

function deferred<T>() {
  let resolve!: (value: T) => void;
  let reject!: (reason: unknown) => void;
  const promise = new Promise<T>((res, rej) => {
    resolve = res;
    reject = rej;
  });
  return { promise, resolve, reject };
}

describe("useAsyncState", () => {
  it("should expose the result and clear the loading flag when the call succeeds", async () => {
    const state = useAsyncState(async (n: number) => n * 2);

    const running = state.execute(21);
    expect(state.isLoading.value).toBe(true);

    expect(await running).toBe(42);
    expect(state.data.value).toBe(42);
    expect(state.isLoading.value).toBe(false);
    expect(state.error.value).toBeNull();
  });

  it("should capture the failure, resolve to undefined and reset loading", async () => {
    const failure = new Error("boom");
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    const state = useAsyncState(async () => {
      throw failure;
    });

    expect(await state.execute()).toBeUndefined();
    expect(state.error.value).toBe(failure);
    expect(state.isLoading.value).toBe(false);
  });

  it("should treat a cancellation as neither a failure nor an error state, but still reset loading", async () => {
    const state = useAsyncState(async () => {
      throw new DOMException("aborted", "AbortError");
    });

    await state.execute();

    expect(state.error.value).toBeNull();
    expect(state.isLoading.value).toBe(false);
  });

  it("should clear the previous error when called again", async () => {
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    let shouldFail = true;
    const state = useAsyncState(async () => {
      if (shouldFail) throw new Error("first");
      return "ok";
    });
    await state.execute();
    shouldFail = false;

    await state.execute();

    expect(state.error.value).toBeNull();
    expect(state.data.value).toBe("ok");
  });

  it("should let only the latest call write state, so a slow older response never overwrites a newer one", async () => {
    const slow = deferred<string>();
    const fast = deferred<string>();
    const queue = [slow, fast];
    const state = useAsyncState(() => queue.shift()!.promise);

    const first = state.execute();
    const second = state.execute();
    fast.resolve("new");
    await second;
    slow.resolve("old");
    await first;

    expect(state.data.value).toBe("new");
    expect(state.isLoading.value).toBe(false);
  });
});
