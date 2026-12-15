import { computed, onMounted, watch, type Ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useChallengesStore } from "../stores/challenges.store";
import { toChallengeDetail } from "../transformers/challenges.transformer";

/** Loads one challenge and exposes its view model; reloads when the route id changes. */
export function useChallengeDetail(id: Ref<string>) {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useChallengesStore();
  const { challenge } = storeToRefs(store);
  const { execute, isLoading, error } = useAsyncState(() => store.loadChallenge(id.value));

  const view = computed(() =>
    challenge.value ? toChallengeDetail(challenge.value, { t, te, d }) : null,
  );

  onMounted(() => void execute());
  watch(id, () => void execute());

  return { view, isLoading, hasError: computed(() => error.value !== null), reload: execute };
}
