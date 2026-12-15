import { ref } from "vue";
import { defineStore } from "pinia";
import { fetchPublicProfiles } from "~/shared/services/users.service";
import type { PublicProfileDto } from "~/shared/services/users.service";
import { useSessionReset } from "~/shared/composables/useSessionReset";

const MAX_IDS_PER_CALL = 50;

/**
 * Names of other people (chat participants, correctors, teachers). Cross-cutting: no vertical of its own and
 * several domains read it, so it lives in the kernel. `ensure` fetches only the ids it has not seen.
 */
export const useUserDirectoryStore = defineStore("userDirectory", () => {
  // ── State ──
  const profiles = ref<Record<string, PublicProfileDto>>({});

  // ── Actions ──
  async function ensure(ids: string[]): Promise<void> {
    const missing = [...new Set(ids)].filter((id) => !profiles.value[id]);
    for (let start = 0; start < missing.length; start += MAX_IDS_PER_CALL) {
      const found = await fetchPublicProfiles(missing.slice(start, start + MAX_IDS_PER_CALL));
      for (const profile of found) profiles.value[profile.id] = profile;
    }
  }

  /** The person's name, or `fallback` while it is unknown. */
  function nameOf(id: string, fallback = ""): string {
    return profiles.value[id]?.displayName ?? fallback;
  }

  /** The person's profile photo, or `null` when they have none or are still unknown. */
  function avatarOf(id: string): string | null {
    return profiles.value[id]?.avatarUrl ?? null;
  }

  function isStaff(id: string): boolean {
    return profiles.value[id]?.staff ?? false;
  }

  function clear(): void {
    profiles.value = {};
  }

  useSessionReset(clear);

  return { profiles, ensure, nameOf, avatarOf, isStaff };
});
