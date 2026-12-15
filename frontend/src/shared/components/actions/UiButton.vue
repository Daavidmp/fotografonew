<script setup lang="ts">
import { computed } from "vue";
import { RouterLink, type RouteLocationRaw } from "vue-router";
import UiSpinner from "../feedback/UiSpinner.vue";

type Variant = "primary" | "secondary" | "ghost" | "danger";
type Size = "sm" | "md" | "lg";

const props = withDefaults(
  defineProps<{
    variant?: Variant;
    size?: Size;
    type?: "button" | "submit";
    loading?: boolean;
    disabled?: boolean;
    block?: boolean;
    /** Renders a link instead of a button. */
    to?: RouteLocationRaw;
    testidPrefix?: string;
  }>(),
  {
    variant: "primary",
    size: "md",
    type: "button",
    loading: false,
    disabled: false,
    block: false,
    to: undefined,
    testidPrefix: "button",
  },
);

const VARIANTS: Record<Variant, string> = {
  primary: "bg-accent text-on-accent hover:bg-accent-hover",
  secondary:
    "bg-surface-raised text-text-primary border border-border-strong hover:bg-surface-overlay",
  ghost: "text-text-secondary hover:bg-surface-raised hover:text-text-primary",
  danger: "bg-danger-soft text-danger border border-danger/40 hover:bg-danger/20",
};

const SIZES: Record<Size, string> = {
  sm: "h-9 px-3 text-sm",
  md: "h-11 px-4 text-sm",
  lg: "h-12 px-6 text-base",
};

const classes = computed(() => [
  "inline-flex items-center justify-center gap-2 rounded-control font-medium transition-colors",
  "disabled:cursor-not-allowed disabled:opacity-50",
  VARIANTS[props.variant],
  SIZES[props.size],
  props.block ? "w-full" : "",
]);
</script>

<template>
  <RouterLink v-if="to" :to="to" :class="classes" :data-testid="`${testidPrefix}-btn`">
    <slot />
  </RouterLink>
  <button
    v-else
    :type="type"
    :class="classes"
    :disabled="disabled || loading"
    :aria-busy="loading"
    :data-testid="`${testidPrefix}-btn`"
  >
    <UiSpinner v-if="loading" :size="16" :testid-prefix="`${testidPrefix}-spinner`" />
    <slot />
  </button>
</template>
