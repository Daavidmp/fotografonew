import { computed, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useTeachersStore } from "../stores/teachers.store";
import { toTeacherCardView, topicOptions } from "../transformers/teachers.transformer";

/** The directory: topic filter, first page and "load more". */
export function useTeachers() {
  const { t, te, d, n } = useI18n({ useScope: "global" });
  const store = useTeachersStore();
  const { teachers } = storeToRefs(store);

  const topic = ref("");
  const page = ref(0);
  const hasMore = ref(false);

  const { isLoading, error, execute } = useAsyncState(async (nextPage: number) => {
    hasMore.value = await store.loadTeachers(topic.value, nextPage);
    page.value = nextPage;
  });

  const cards = computed(() =>
    teachers.value.map((dto) => toTeacherCardView(dto, { t, te, d, n })),
  );
  const topics = computed(() => topicOptions({ t, te }));

  const load = () => execute(0);
  const loadMore = () => execute(page.value + 1);
  watch(topic, load);

  return {
    topic,
    topics,
    cards,
    hasMore,
    isLoading,
    hasError: computed(() => error.value !== null),
    load,
    loadMore,
  };
}
