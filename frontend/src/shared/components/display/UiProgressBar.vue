<script setup lang="ts">
import { computed } from "vue";

const props = withDefaults(
  defineProps<{ value: number; max?: number; label?: string; testidPrefix?: string }>(),
  {
    max: 100,
    label: undefined,
    testidPrefix: "progress-bar",
  },
);

const percent = computed(() =>
  props.max <= 0 ? 0 : Math.min(100, Math.max(0, (props.value / props.max) * 100)),
);
</script>

<template>
  <div
    role="progressbar"
    :aria-valuenow="value"
    :aria-valuemin="0"
    :aria-valuemax="max"
    :aria-label="label"
    :data-testid="`${testidPrefix}-misc`"
    class="h-2 w-full overflow-hidden rounded-full bg-surface-overlay"
  >
    <div
      class="h-full rounded-full bg-accent transition-[width]"
      :style="{ width: `${percent}%` }"
    />
  </div>
</template>
