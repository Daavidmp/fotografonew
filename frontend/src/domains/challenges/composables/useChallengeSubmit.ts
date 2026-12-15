import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useChallengesStore } from "../stores/challenges.store";
import { submitErrorMessage } from "../transformers/challenges.transformer";

/** Sends the photo of a challenge; keeps the XP earned and the inline error (403 / 409 / 422). */
export function useChallengeSubmit() {
  const { t, te } = useI18n({ useScope: "global" });
  const store = useChallengesStore();
  const earnedXp = ref<number | null>(null);

  const { execute, isLoading, error } = useAsyncState(
    async (challengeId: string, photoId: string) => {
      earnedXp.value = null;
      earnedXp.value = (await store.submit(challengeId, photoId)).xpAwarded;
    },
  );

  const errorMessage = computed(() =>
    error.value ? submitErrorMessage(error.value, { t, te }) : null,
  );

  return { submit: execute, isLoading, earnedXp, errorMessage };
}
