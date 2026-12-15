<script setup lang="ts">
import UiIcon, { type IconName } from "../display/UiIcon.vue";

withDefaults(
  defineProps<{
    title: string;
    description?: string;
    icon?: IconName;
    testidPrefix?: string;
  }>(),
  { description: undefined, icon: "sparkles", testidPrefix: "empty-state" },
);
</script>

<template>
  <div
    :data-testid="`${testidPrefix}-misc`"
    class="flex flex-col items-center gap-3 rounded-card border border-dashed border-border-strong px-6 py-12 text-center"
  >
    <span class="flex size-12 items-center justify-center rounded-full bg-accent-soft text-accent">
      <UiIcon :name="icon" :size="24" />
    </span>
    <p :data-testid="`${testidPrefix}-title-txt`" class="text-base font-semibold">{{ title }}</p>
    <p
      v-if="description"
      :data-testid="`${testidPrefix}-description-txt`"
      class="max-w-sm text-sm text-text-secondary"
    >
      {{ description }}
    </p>
    <slot />
  </div>
</template>
