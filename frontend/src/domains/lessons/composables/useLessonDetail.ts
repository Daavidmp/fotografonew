import { computed, onMounted, watch, type Ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";
import { toLessonDetail, toTopicNames } from "../transformers/lessons.transformer";

/** Loads one lesson and exposes its view model; reloads when the route id changes. */
export function useLessonDetail(id: Ref<string>) {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useLessonsStore();
  const { lesson, topicOptions } = storeToRefs(store);

  const load = useAsyncState(async () => {
    await Promise.all([store.loadLesson(id.value), store.ensureTopics()]);
  });

  const topicNames = computed(() => toTopicNames(topicOptions.value));
  const view = computed(() =>
    lesson.value ? toLessonDetail(lesson.value, { t, te, d }, topicNames.value) : null,
  );

  onMounted(() => void load.execute());
  watch(id, () => void load.execute());

  return {
    view,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    reload: load.execute,
  };
}
