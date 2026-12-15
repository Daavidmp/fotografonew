import { computed } from "vue";
import { storeToRefs } from "pinia";
import { NAV_ENTRIES } from "~/app/navigation";
import { useAuthenticationStore } from "~/shared/stores/authentication";

/** The navigation entries the current person may see. */
export function useNavEntries() {
  const { isStaff } = storeToRefs(useAuthenticationStore());
  const entries = computed(() => NAV_ENTRIES.filter((entry) => !entry.staffOnly || isStaff.value));
  const primaryEntries = computed(() => entries.value.filter((entry) => entry.primary));
  const secondaryEntries = computed(() => entries.value.filter((entry) => !entry.primary));
  return { entries, primaryEntries, secondaryEntries };
}
