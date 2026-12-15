import { computed, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { errorStatus } from "~/shared/transformers/apiError.transformer";
import { useChallengesStore } from "../stores/challenges.store";
import { toChallengeCard } from "../transformers/challenges.transformer";

const HTTP_NOT_FOUND = 404;

/** Today's challenge, loaded when the component appears. A 404 means "none today", not a failure. */
export function useChallengeDaily() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useChallengesStore();
  const { daily } = storeToRefs(store);
  const { execute, isLoading, error } = useAsyncState(() => store.loadDaily());

  const card = computed(() => (daily.value ? toChallengeCard(daily.value, { t, te, d }) : null));
  const isMissing = computed(() => errorStatus(error.value) === HTTP_NOT_FOUND);
  const hasError = computed(() => error.value !== null && !isMissing.value);

  onMounted(() => void execute());

  return { card, isLoading, isMissing, hasError, reload: execute };
}
