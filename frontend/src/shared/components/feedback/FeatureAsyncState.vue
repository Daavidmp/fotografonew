<script setup lang="ts">
import UiButton from "../actions/UiButton.vue";
import UiEmptyState from "./UiEmptyState.vue";
import UiSpinner from "./UiSpinner.vue";

/**
 * The three states every remote view has: loading, failed (with retry) and empty. The default slot is the content
 * and only renders when there is something to show. Props in, events out: the caller owns the data and the retry.
 */
withDefaults(
  defineProps<{
    isLoading: boolean;
    hasError?: boolean;
    isEmpty?: boolean;
    emptyTitle?: string;
    emptyDescription?: string;
    testidPrefix?: string;
  }>(),
  {
    hasError: false,
    isEmpty: false,
    emptyTitle: undefined,
    emptyDescription: undefined,
    testidPrefix: "async-state",
  },
);

defineEmits<{ retry: [] }>();
</script>

<template>
  <div
    v-if="isLoading"
    class="flex justify-center py-16"
    :data-testid="`${testidPrefix}-loading-misc`"
  >
    <UiSpinner :testid-prefix="`${testidPrefix}-loading`" />
  </div>
  <div
    v-else-if="hasError"
    :data-testid="`${testidPrefix}-error-misc`"
    class="flex flex-col items-center gap-4 rounded-card bg-danger-soft px-6 py-10 text-center"
  >
    <p :data-testid="`${testidPrefix}-error-txt`" class="text-sm text-danger">
      {{ $t("generic.states.error") }}
    </p>
    <UiButton
      variant="secondary"
      size="sm"
      :testid-prefix="`${testidPrefix}-retry`"
      @click="$emit('retry')"
    >
      {{ $t("generic.actions.retry") }}
    </UiButton>
  </div>
  <UiEmptyState
    v-else-if="isEmpty"
    :title="emptyTitle ?? $t('generic.states.empty')"
    :description="emptyDescription"
    :testid-prefix="`${testidPrefix}-empty`"
  />
  <slot v-else />
</template>
