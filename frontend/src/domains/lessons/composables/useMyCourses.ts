import { computed, onMounted, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";
import { toLessonCard } from "../transformers/lessons.transformer";

type MyCoursesTab = "completed" | "saved";

/** The profile's "My courses": the lessons already finished and the ones saved to watch later. */
export function useMyCourses() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useLessonsStore();
  const { completed, favorites } = storeToRefs(store);

  const tab = ref<MyCoursesTab>("completed");
  const tabs = computed(() => [
    { id: "completed", label: t("lessons.myCourses.tabs.completed") },
    { id: "saved", label: t("lessons.myCourses.tabs.saved") },
  ]);

  const { execute, isLoading, error } = useAsyncState(() =>
    tab.value === "completed" ? store.loadCompleted() : store.loadFavorites(0),
  );

  const cards = computed(() =>
    (tab.value === "completed" ? completed.value : favorites.value).map((item) =>
      toLessonCard(item, { t, te, d }),
    ),
  );

  watch(tab, () => void execute());
  onMounted(() => void execute());

  return {
    tab,
    tabs,
    cards,
    isLoading,
    hasError: computed(() => error.value !== null),
    reload: execute,
  };
}
