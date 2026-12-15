import { computed, onMounted, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useChallengesStore } from "../stores/challenges.store";
import {
  toCategoryOptions,
  toChallengeCard,
  toSubmissionView,
} from "../transformers/challenges.transformer";

/** The catalogue screen's state: tab (catalogue or my submissions), category filter, paging and the derived cards. */
export function useChallengeCatalogue() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useChallengesStore();
  const { catalog, catalogHasMore, mySubmissions, submissionsHasMore } = storeToRefs(store);

  const tab = ref("all");
  const category = ref("");
  const page = ref(0);

  async function loadPage(target: number): Promise<void> {
    await (tab.value === "mine"
      ? store.loadMySubmissions(target)
      : store.loadCatalog(category.value, target));
    page.value = target;
  }

  const first = useAsyncState(() => loadPage(0));
  const more = useAsyncState(() => loadPage(page.value + 1));

  const i18n = { t, te, d };
  const cards = computed(() => catalog.value.map((item) => toChallengeCard(item, i18n)));
  const submissions = computed(() =>
    mySubmissions.value.map((item) => toSubmissionView(item, i18n)),
  );
  const hasMore = computed(() =>
    tab.value === "mine" ? submissionsHasMore.value : catalogHasMore.value,
  );
  const categoryOptions = computed(() => [
    { id: "", label: t("challenges.filters.allCategories") },
    ...toCategoryOptions(i18n),
  ]);
  const tabs = computed(() => [
    { id: "all", label: t("challenges.tabs.all") },
    { id: "mine", label: t("challenges.tabs.mine") },
  ]);

  onMounted(() => void first.execute());
  watch([tab, category], () => void first.execute());

  return {
    tab,
    tabs,
    category,
    categoryOptions,
    cards,
    submissions,
    hasMore,
    isLoading: first.isLoading,
    hasError: computed(() => first.error.value !== null),
    isLoadingMore: more.isLoading,
    reload: first.execute,
    loadMore: more.execute,
  };
}
