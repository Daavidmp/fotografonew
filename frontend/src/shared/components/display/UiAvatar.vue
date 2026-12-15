<script setup lang="ts">
import { computed } from "vue";

const props = withDefaults(defineProps<{ name: string; size?: number; testidPrefix?: string }>(), {
  size: 40,
  testidPrefix: "avatar",
});

const initials = computed(() =>
  props.name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((word) => word[0]!.toUpperCase())
    .join(""),
);
</script>

<template>
  <span
    :data-testid="`${testidPrefix}-txt`"
    :aria-label="name"
    class="inline-flex shrink-0 select-none items-center justify-center rounded-full bg-accent-soft font-semibold text-accent"
    :style="{ width: `${size}px`, height: `${size}px`, fontSize: `${Math.round(size * 0.38)}px` }"
  >
    {{ initials }}
  </span>
</template>
