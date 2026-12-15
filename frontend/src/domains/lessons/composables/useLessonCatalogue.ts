import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useLessonsStore } from "../stores/lessons.store";
import { toLessonCard, toLevelOptions, toTopicNames } from "../transformers/lessons.transformer";

const SEARCH_DEBOUNCE_MS = 300;

/** The catalogue screen's state: tab, filters, paging and the cards derived from the store. */
export function useLessonCatalogue() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useLessonsStore();
  const { catalog, catalogHasMore, favorites, favoritesHasMore, topicOptions } = storeToRefs(store);

  const tab = ref("all");
  const filters = reactive({ topic: "", level: "", q: "" });
  const page = ref(0);

  async function loadPage(target: number): Promise<void> {
    await (tab.value === "favorites"
      ? store.loadFavorites(target)
      : store.loadCatalog({ ...filters }, target));
    page.value = target;
  }

  const first = useAsyncState(() => loadPage(0));
  const more = useAsyncState(() => loadPage(page.value + 1));
  const topics = useAsyncState(() => store.ensureTopics());

  const items = computed(() => (tab.value === "favorites" ? favorites.value : catalog.value));
  const hasMore = computed(() =>
    tab.value === "favorites" ? favoritesHasMore.value : catalogHasMore.value,
  );

  const topicNames = computed(() => toTopicNames(topicOptions.value));
  const cards = computed(() =>
    items.value.map((item) => toLessonCard(item, { t, te, d }, topicNames.value)),
  );
  const topicSelect = computed(() => [
    { id: "", label: t("lessons.filters.allTopics") },
    ...topicOptions.value,
  ]);
  const levelSelect = computed(() => [
    { id: "", label: t("lessons.filters.allLevels") },
    ...toLevelOptions({ t, te }),
  ]);
  const tabs = computed(() => [
    { id: "all", label: t("lessons.tabs.all") },
    { id: "favorites", label: t("lessons.tabs.favorites") },
  ]);

  let searchTimer: ReturnType<typeof setTimeout> | undefined;
  watch(
    () => filters.q,
    () => {
      clearTimeout(searchTimer);
      searchTimer = setTimeout(() => void first.execute(), SEARCH_DEBOUNCE_MS);
    },
  );
  watch([tab, () => filters.topic, () => filters.level], () => void first.execute());

  onMounted(() => {
    void topics.execute();
    void first.execute();
  });
  onBeforeUnmount(() => clearTimeout(searchTimer));

  return {
    tab,
    tabs,
    filters,
    topicSelect,
    levelSelect,
    cards,
    hasMore,
    isLoading: first.isLoading,
    hasError: computed(() => first.error.value !== null),
    isLoadingMore: more.isLoading,
    reload: first.execute,
    loadMore: more.execute,
  };
}
