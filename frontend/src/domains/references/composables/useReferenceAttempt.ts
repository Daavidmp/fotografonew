import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useReferencesStore } from "../stores/references.store";
import { attemptErrorMessage } from "../transformers/references.transformer";

/** Sends the photo of an attempt at recreating a reference; keeps the XP earned and the inline error. */
export function useReferenceAttempt() {
  const { t, te } = useI18n({ useScope: "global" });
  const store = useReferencesStore();
  const earnedXp = ref<number | null>(null);

  const { execute, isLoading, error } = useAsyncState(
    async (referenceId: string, photoId: string) => {
      earnedXp.value = null;
      earnedXp.value = (await store.attempt(referenceId, photoId)).xpAwarded;
    },
  );

  const errorMessage = computed(() =>
    error.value ? attemptErrorMessage(error.value, { t, te }) : null,
  );

  return { attempt: execute, isLoading, earnedXp, errorMessage };
}
