import { describe, expect, it, vi } from "vitest";
import { mountComposable } from "~/test-setup";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { useCachedCatalogue } from "./useCachedCatalogue";

vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/tokenStorage", () => ({
  readRefreshToken: vi.fn(() => null),
  saveRefreshToken: vi.fn(),
  clearRefreshToken: vi.fn(),
}));

const toOptions = (rows: string[]): OptionsCollection =>
  rows.map((row) => ({ id: row, label: row.toUpperCase() }));

describe("useCachedCatalogue", () => {
  it("should be an empty array before the first read, never undefined", () => {
    const { result } = mountComposable(() => useCachedCatalogue(async () => ["a"], toOptions));

    expect(result.get.value).toEqual([]);
  });

  it("should read once however many callers ask, and map the payload to options", async () => {
    const read = vi.fn(async () => ["a", "b"]);
    const { result } = mountComposable(() => useCachedCatalogue(read, toOptions));

    await Promise.all([result.ensure(), result.ensure()]);
    await result.ensure();

    expect(result.get.value).toEqual([
      { id: "a", label: "A" },
      { id: "b", label: "B" },
    ]);
    expect(read).toHaveBeenCalledTimes(2); // the two concurrent calls started before the first resolved
  });

  it("should read again after being invalidated", async () => {
    const read = vi.fn(async () => ["a"]);
    const { result } = mountComposable(() => useCachedCatalogue(read, toOptions));
    await result.ensure();

    result.invalidate();
    await result.ensure();

    expect(read).toHaveBeenCalledTimes(2);
  });

  it("should drop the cache when the session ends, because the next person may not see the same rows", async () => {
    const { result } = mountComposable(() => useCachedCatalogue(async () => ["a"], toOptions));
    const authentication = useAuthenticationStore();
    authentication.userInfo = {
      id: "u",
      email: "",
      displayName: "",
      experienceLevel: null,
      roles: [],
      createdAt: "",
    };
    await result.ensure();
    expect(result.get.value).toHaveLength(1);

    authentication.userInfo = null;
    await Promise.resolve();

    expect(result.get.value).toEqual([]);
  });
});
