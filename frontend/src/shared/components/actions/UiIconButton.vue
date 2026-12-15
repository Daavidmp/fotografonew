<script setup lang="ts">
import UiIcon, { type IconName } from "../display/UiIcon.vue";

withDefaults(
  defineProps<{
    icon: IconName;
    /** Accessible name: an icon-only control has no text of its own. */
    label: string;
    disabled?: boolean;
    active?: boolean;
    testidPrefix?: string;
  }>(),
  { disabled: false, active: false, testidPrefix: "icon-button" },
);
</script>

<template>
  <button
    type="button"
    :aria-label="label"
    :title="label"
    :disabled="disabled"
    :aria-pressed="active"
    :data-testid="`${testidPrefix}-btn`"
    class="inline-flex size-10 items-center justify-center rounded-full text-text-secondary transition-colors hover:bg-surface-raised hover:text-text-primary disabled:cursor-not-allowed disabled:opacity-50"
    :class="{ 'bg-accent-soft text-accent': active }"
  >
    <UiIcon :name="icon" />
  </button>
</template>
