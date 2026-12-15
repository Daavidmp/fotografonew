import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { usePlansStore } from "../stores/plans.store";
import { startErrorMessage, type InlineMessage } from "../transformers/plans.transformer";
import type { BillingInterval } from "../services/plans.service";

/** Starting the trial (402/409 explained inline, never an error toast) and cancelling at the end of the period. */
export function useSubscriptionActions() {
  const { t, te } = useI18n({ useScope: "global" });
  const store = usePlansStore();

  const interval = ref<BillingInterval>("MONTH");
  const success = ref<string | null>(null);

  const starting = useAsyncState(async (planCode: string) => {
    await store.start(planCode, interval.value);
    success.value = t("plans.messages.started");
  });
  const cancelling = useAsyncState(async () => {
    await store.cancel();
    success.value = t("plans.messages.cancelled");
  });

  const message = computed<InlineMessage | null>(() => {
    if (success.value) return { tone: "info", text: success.value };
    // A failed cancel is already toasted by the interceptor, so only the start failure speaks inline.
    return starting.error.value ? startErrorMessage(starting.error.value, { t, te }) : null;
  });

  async function startTrial(planCode: string): Promise<void> {
    success.value = null;
    await starting.execute(planCode);
  }

  async function cancel(): Promise<void> {
    success.value = null;
    await cancelling.execute();
  }

  return {
    interval,
    message,
    isStarting: starting.isLoading,
    isCancelling: cancelling.isLoading,
    startTrial,
    cancel,
  };
}
