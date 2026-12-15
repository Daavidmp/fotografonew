import { computed, onMounted, watch, type Ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useReferencesStore } from "../stores/references.store";
import { toAttemptView, toReferenceDetail } from "../transformers/references.transformer";

/** Loads one reference and my earlier attempts at it; reloads when the route id changes. */
export function useReferenceDetail(id: Ref<string>) {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useReferencesStore();
  const { reference, myAttempts } = storeToRefs(store);

  const load = useAsyncState(() => store.loadReference(id.value));
  // The attempts are a side panel: if they fail the reference still shows.
  const attempts = useAsyncState(() => store.loadMyAttempts());

  const view = computed(() =>
    reference.value ? toReferenceDetail(reference.value, { t, te, d }) : null,
  );
  const attemptViews = computed(() =>
    myAttempts.value
      .filter((attempt) => attempt.referenceId === id.value)
      .map((attempt) => toAttemptView(attempt, { t, te, d })),
  );

  function loadAll(): void {
    void load.execute();
    void attempts.execute();
  }

  onMounted(loadAll);
  watch(id, loadAll);

  return {
    view,
    attempts: attemptViews,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    reload: load.execute,
    reloadAttempts: attempts.execute,
  };
}
