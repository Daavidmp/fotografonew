<script setup lang="ts">
type Tone = "neutral" | "accent" | "success" | "warning" | "danger";

const props = withDefaults(defineProps<{ tone?: Tone; testidPrefix?: string }>(), {
  tone: "neutral",
  testidPrefix: "badge",
});

const TONES: Record<Tone, string> = {
  neutral: "bg-surface-overlay text-text-secondary",
  accent: "bg-accent-soft text-accent",
  success: "bg-success-soft text-success",
  warning: "bg-warning-soft text-warning",
  danger: "bg-danger-soft text-danger",
};
</script>

<template>
  <span
    :data-testid="`${props.testidPrefix}-txt`"
    class="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium"
    :class="TONES[props.tone]"
  >
    <slot />
  </span>
</template>
