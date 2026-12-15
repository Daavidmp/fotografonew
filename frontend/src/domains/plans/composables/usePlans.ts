import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { usePlansStore } from "../stores/plans.store";
import { toPlanView, toSubscriptionView } from "../transformers/plans.transformer";

/** The catalogue and my plan as view models, with one `load` for the page. */
export function usePlans() {
  const { t, te, d, n } = useI18n({ useScope: "global" });
  const store = usePlansStore();
  const { plans, mine } = storeToRefs(store);

  const catalogue = useAsyncState(() => store.loadPlans());
  const subscription = useAsyncState(() => store.loadMine());

  const planViews = computed(() => plans.value.map((plan) => toPlanView(plan, { t, te, d, n })));
  const subscriptionView = computed(() =>
    mine.value ? toSubscriptionView(mine.value, { t, te, d }) : null,
  );

  async function load(): Promise<void> {
    await Promise.all([catalogue.execute(), subscription.execute()]);
  }

  return {
    planViews,
    subscriptionView,
    isLoading: computed(() => catalogue.isLoading.value || subscription.isLoading.value),
    hasError: computed(() => catalogue.error.value !== null || subscription.error.value !== null),
    load,
  };
}
