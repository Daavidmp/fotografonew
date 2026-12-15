<script setup lang="ts">
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import type { SubscriptionView } from "../transformers/plans.transformer";

defineProps<{ subscription: SubscriptionView; isCancelling: boolean }>();
defineEmits<{ cancel: [] }>();
</script>

<template>
  <UiCard testid-prefix="plans--current">
    <h2 data-testid="plans--current--title-txt" class="text-sm text-text-secondary">
      {{ $t("plans.current.title") }}
    </h2>
    <div class="mt-1 flex flex-wrap items-center gap-2">
      <p data-testid="plans--current--name-txt" class="text-xl font-bold">
        {{ subscription.planName }}
      </p>
      <UiBadge
        v-if="subscription.statusLabel"
        tone="accent"
        testid-prefix="plans--current--status"
        >{{ subscription.statusLabel }}</UiBadge
      >
    </div>
    <p data-testid="plans--current--quota-txt" class="mt-2 text-sm text-text-secondary">
      {{ $t("plans.corrections") }}: {{ subscription.quotaLabel }}
    </p>
    <p
      v-if="subscription.periodLabel"
      data-testid="plans--current--period-txt"
      class="text-sm text-text-secondary"
    >
      {{ subscription.periodLabel }}
    </p>
    <p
      v-if="subscription.isCancelling"
      data-testid="plans--current--cancelling-txt"
      class="mt-2 text-sm text-warning"
    >
      {{ $t("plans.current.cancelling") }}
    </p>
    <UiButton
      v-if="subscription.canCancel"
      class="mt-4"
      variant="danger"
      :loading="isCancelling"
      testid-prefix="plans--current--cancel"
      @click="$emit('cancel')"
    >
      {{ $t("plans.actions.cancel") }}
    </UiButton>
  </UiCard>
</template>
