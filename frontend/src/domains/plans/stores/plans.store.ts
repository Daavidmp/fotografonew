import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import {
  cancelSubscription,
  fetchMySubscription,
  fetchPlans,
  startSubscription,
  type BillingInterval,
  type PlanDto,
  type SubscriptionDto,
} from "../services/plans.service";

/** The plan catalogue and my own plan; starting or cancelling replaces my plan with what the backend answers. */
export const usePlansStore = defineStore("plans", () => {
  // ── State ──
  const plans = ref<PlanDto[]>([]);
  const mine = ref<SubscriptionDto | null>(null);

  // ── Actions ──
  async function loadPlans(): Promise<void> {
    plans.value = await fetchPlans();
  }

  async function loadMine(): Promise<void> {
    mine.value = await fetchMySubscription();
  }

  async function start(planCode: string, interval: BillingInterval): Promise<void> {
    mine.value = await startSubscription({ planCode, interval });
  }

  async function cancel(): Promise<void> {
    mine.value = await cancelSubscription();
  }

  useSessionReset(() => {
    mine.value = null;
  });

  return { plans, mine, loadPlans, loadMine, start, cancel };
});
