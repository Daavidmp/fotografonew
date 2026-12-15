<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useI18n } from "vue-i18n";
import UiButton from "~/shared/components/actions/UiButton.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import UiModal from "~/shared/components/overlay/UiModal.vue";
import PlanCard from "../components/PlanCard.vue";
import PlanCurrent from "../components/PlanCurrent.vue";
import { usePlans } from "../composables/usePlans";
import { useSubscriptionActions } from "../composables/useSubscriptionActions";
import { BILLING_INTERVALS } from "../transformers/plans.transformer";

const { t } = useI18n({ useScope: "global" });
const { planViews, subscriptionView, isLoading, hasError, load } = usePlans();
const actions = useSubscriptionActions();

const confirmingCancel = ref(false);
const intervalTabs = computed<OptionsCollection>(() =>
  BILLING_INTERVALS.map((id) => ({ id, label: t(`plans.interval.${id}`) })),
);
const interval = computed({
  get: () => actions.interval.value,
  set: (value: string) => {
    actions.interval.value = value === "YEAR" ? "YEAR" : "MONTH";
  },
});

async function confirmCancel(): Promise<void> {
  confirmingCancel.value = false;
  await actions.cancel();
}

onMounted(load);
</script>

<template>
  <LayoutPage
    :title="$t('plans.title')"
    :subtitle="$t('plans.subtitle')"
    testid-prefix="plans--page"
  >
    <FeatureAsyncState
      :is-loading="isLoading && !subscriptionView"
      :has-error="hasError && !subscriptionView"
      testid-prefix="plans--page--state"
      @retry="load"
    >
      <template v-if="subscriptionView">
        <PlanCurrent
          :subscription="subscriptionView"
          :is-cancelling="actions.isCancelling.value"
          @cancel="confirmingCancel = true"
        />

        <p
          v-if="actions.message.value"
          data-testid="plans--page--message-txt"
          role="status"
          class="rounded-control px-4 py-3 text-sm"
          :class="
            actions.message.value.tone === 'error'
              ? 'bg-danger-soft text-danger'
              : 'bg-accent-soft text-accent'
          "
        >
          {{ actions.message.value.text }}
        </p>

        <section class="flex flex-col gap-3">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <h2 data-testid="plans--page--catalogue-title-txt" class="text-lg font-semibold">
              {{ $t("plans.catalogue") }}
            </h2>
            <FeatureTabs
              v-model="interval"
              :tabs="intervalTabs"
              testid-prefix="plans--page--interval"
            />
          </div>
          <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <PlanCard
              v-for="plan in planViews"
              :key="plan.code"
              :plan="plan"
              :interval="actions.interval.value"
              :can-start="!subscriptionView.hasLiveSubscription"
              :is-starting="actions.isStarting.value"
              @try="actions.startTrial(plan.code)"
            />
          </div>
        </section>
      </template>
    </FeatureAsyncState>

    <UiModal
      v-if="confirmingCancel"
      :title="$t('plans.cancelDialog.title')"
      testid-prefix="plans--page--cancel"
      @close="confirmingCancel = false"
    >
      <p data-testid="plans--page--cancel-body-txt" class="text-sm text-text-secondary">
        {{ $t("plans.cancelDialog.body") }}
      </p>
      <div class="mt-5 flex flex-wrap justify-end gap-2">
        <UiButton
          variant="ghost"
          testid-prefix="plans--page--cancel-keep"
          @click="confirmingCancel = false"
        >
          {{ $t("plans.actions.keep") }}
        </UiButton>
        <UiButton
          variant="danger"
          testid-prefix="plans--page--cancel-confirm"
          @click="confirmCancel"
        >
          {{ $t("plans.actions.confirmCancel") }}
        </UiButton>
      </div>
    </UiModal>
  </LayoutPage>
</template>
