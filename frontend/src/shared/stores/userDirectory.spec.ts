// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as usersService from "~/shared/services/users.service";
import { useUserDirectoryStore } from "./userDirectory";

vi.mock("~/shared/services/users.service");
vi.mock("~/shared/services/auth.service");

const profile = (id: string, displayName: string, staff = false) => ({
  id,
  displayName,
  staff,
  active: true,
});

describe("userDirectory store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should fetch only the people it has not seen, each at most once", async () => {
    vi.mocked(usersService.fetchPublicProfiles).mockImplementation(async (ids) =>
      ids.map((id) => profile(id, `Persona ${id}`)),
    );
    const store = useUserDirectoryStore();

    await store.ensure(["a", "b", "a"]);
    await store.ensure(["b", "c"]);

    expect(usersService.fetchPublicProfiles).toHaveBeenNthCalledWith(1, ["a", "b"]);
    expect(usersService.fetchPublicProfiles).toHaveBeenNthCalledWith(2, ["c"]);
    expect(store.nameOf("c")).toBe("Persona c");
  });

  it("should ask in batches of 50, the most the backend accepts per call", async () => {
    vi.mocked(usersService.fetchPublicProfiles).mockResolvedValue([]);
    const ids = Array.from({ length: 120 }, (_, i) => `id-${i}`);

    await useUserDirectoryStore().ensure(ids);

    expect(
      vi.mocked(usersService.fetchPublicProfiles).mock.calls.map(([batch]) => batch.length),
    ).toEqual([50, 50, 20]);
  });

  it("should use the fallback while a person is unknown and tell staff apart", async () => {
    vi.mocked(usersService.fetchPublicProfiles).mockResolvedValue([profile("t", "Teo", true)]);
    const store = useUserDirectoryStore();

    expect(store.nameOf("t", "…")).toBe("…");
    await store.ensure(["t"]);

    expect(store.nameOf("t", "…")).toBe("Teo");
    expect(store.isStaff("t")).toBe(true);
    expect(store.isStaff("nobody")).toBe(false);
  });
});
