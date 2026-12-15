<script setup lang="ts">
import { computed } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { BillingInterval } from "../services/plans.service";
import type { PlanView } from "../transformers/plans.transformer";

const props = defineProps<{
  plan: PlanView;
  interval: BillingInterval;
  canStart: boolean;
  isStarting: boolean;
}>();
defineEmits<{ try: [] }>();

const priceLabel = computed(() =>
  props.interval === "YEAR" ? props.plan.yearlyPriceLabel : props.plan.monthlyPriceLabel,
);
const prefix = computed(() => `plans--plan-${props.plan.code}`);
</script>

<template>
  <UiCard :testid-prefix="prefix">
    <div class="flex h-full flex-col gap-3">
      <h3 :data-testid="`${prefix}-name-txt`" class="text-lg font-semibold">{{ plan.name }}</h3>
      <p :data-testid="`${prefix}-price-txt`" class="text-xl font-bold">{{ priceLabel }}</p>
      <ul class="flex flex-col gap-1.5 text-sm text-text-secondary">
        <li :data-testid="`${prefix}-quota-txt`" class="flex items-center gap-2">
          <UiIcon name="check" :size="16" class="text-success" />
          {{ $t("plans.corrections") }}: {{ plan.quotaLabel }}
        </li>
        <li
          v-for="(feature, index) in plan.features"
          :key="feature"
          :data-testid="`${prefix}-feature-${index}-txt`"
          class="flex items-center gap-2"
        >
          <UiIcon name="check" :size="16" class="text-success" />
          {{ feature }}
        </li>
      </ul>
      <p
        v-if="plan.trialLabel"
        :data-testid="`${prefix}-trial-txt`"
        class="text-xs text-text-muted"
      >
        {{ plan.trialLabel }}
      </p>
      <UiButton
        v-if="plan.canTry && canStart"
        class="mt-auto"
        block
        :loading="isStarting"
        :testid-prefix="`${prefix}-try`"
        @click="$emit('try')"
      >
        {{ $t("plans.actions.tryPremium") }}
      </UiButton>
    </div>
  </UiCard>
</template>
