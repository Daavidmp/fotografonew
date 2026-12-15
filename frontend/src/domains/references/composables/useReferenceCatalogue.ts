import { computed, onMounted, reactive, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useReferencesStore } from "../stores/references.store";
import {
  toDifficultyOptions,
  toKindOptions,
  toReferenceCard,
} from "../transformers/references.transformer";

/** The catalogue screen's state: tab, kind and difficulty filters, paging and the cards derived from the store. */
export function useReferenceCatalogue() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useReferencesStore();
  const { catalog, catalogHasMore, favorites, favoritesHasMore } = storeToRefs(store);

  const tab = ref("all");
  const filters = reactive({ kind: "", difficulty: "" });
  const page = ref(0);

  async function loadPage(target: number): Promise<void> {
    await (tab.value === "favorites"
      ? store.loadFavorites(target)
      : store.loadCatalog({ ...filters }, target));
    page.value = target;
  }

  const first = useAsyncState(() => loadPage(0));
  const more = useAsyncState(() => loadPage(page.value + 1));

  const i18n = { t, te, d };
  const items = computed(() => (tab.value === "favorites" ? favorites.value : catalog.value));
  const cards = computed(() => items.value.map((item) => toReferenceCard(item, i18n)));
  const hasMore = computed(() =>
    tab.value === "favorites" ? favoritesHasMore.value : catalogHasMore.value,
  );
  const kindOptions = computed(() => [
    { id: "", label: t("references.filters.allKinds") },
    ...toKindOptions(i18n),
  ]);
  const difficultyOptions = computed(() => [
    { id: "", label: t("references.filters.allDifficulties") },
    ...toDifficultyOptions(i18n),
  ]);
  const tabs = computed(() => [
    { id: "all", label: t("references.tabs.all") },
    { id: "favorites", label: t("references.tabs.favorites") },
  ]);

  onMounted(() => void first.execute());
  watch([tab, () => filters.kind, () => filters.difficulty], () => void first.execute());

  return {
    tab,
    tabs,
    filters,
    kindOptions,
    difficultyOptions,
    cards,
    hasMore,
    isLoading: first.isLoading,
    hasError: computed(() => first.error.value !== null),
    isLoadingMore: more.isLoading,
    reload: first.execute,
    loadMore: more.execute,
  };
}
