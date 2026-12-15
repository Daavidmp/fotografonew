import { computed, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";
import { toLessonCard } from "../transformers/lessons.transformer";

const MAX_CONTINUE = 3;

/** Up to three lessons to keep watching, loaded when the component appears. */
export function useContinueLessons() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useLessonsStore();
  const { continueList } = storeToRefs(store);
  const { execute, isLoading, error } = useAsyncState(() => store.loadContinue());

  const cards = computed(() =>
    continueList.value.slice(0, MAX_CONTINUE).map((item) => toLessonCard(item, { t, te, d })),
  );

  onMounted(() => void execute());

  return { cards, isLoading, hasError: computed(() => error.value !== null), reload: execute };
}
