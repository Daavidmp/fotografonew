<script setup lang="ts">
import UiIcon from "~/shared/components/display/UiIcon.vue";

const model = defineModel<boolean>({ required: true });

withDefaults(
  defineProps<{
    label: string;
    /** Second line under the label (box and switch only). */
    description?: string;
    /** `box`: a classic tick. `switch`: an on/off setting. `chip`: one of several options to pick. */
    variant?: "box" | "switch" | "chip";
    disabled?: boolean;
    testidPrefix?: string;
  }>(),
  { description: undefined, variant: "box", disabled: false, testidPrefix: "checkbox" },
);
</script>

<template>
  <!-- The real <input> stays in the DOM (visually hidden): keyboard, screen readers and forms work as usual. -->
  <label
    :data-testid="`${testidPrefix}-misc`"
    class="group inline-flex cursor-pointer items-center select-none has-disabled:cursor-not-allowed has-disabled:opacity-50"
    :class="
      variant === 'chip'
        ? 'gap-1.5 rounded-full border border-border-strong bg-surface-card px-3.5 py-1.5 text-sm font-medium text-text-secondary transition-colors hover:border-text-muted hover:text-text-primary has-checked:border-accent has-checked:bg-accent-soft has-checked:text-accent has-focus-visible:ring-4 has-focus-visible:ring-accent/25'
        : 'gap-3 text-sm'
    "
  >
    <input
      v-model="model"
      type="checkbox"
      :disabled="disabled"
      :data-testid="`${testidPrefix}-check`"
      class="sr-only"
    />

    <span
      v-if="variant === 'box'"
      aria-hidden="true"
      class="flex size-5 shrink-0 items-center justify-center rounded-md border-2 border-border-strong bg-surface-card text-on-accent transition-all group-hover:border-text-muted group-has-checked:border-accent group-has-checked:bg-accent group-has-focus-visible:ring-4 group-has-focus-visible:ring-accent/25 group-active:scale-90"
    >
      <UiIcon
        name="check"
        :size="14"
        class="scale-0 stroke-3 transition-transform duration-150 group-has-checked:scale-100"
      />
    </span>

    <span
      v-else-if="variant === 'switch'"
      aria-hidden="true"
      class="relative inline-flex h-6 w-11 shrink-0 items-center rounded-full border border-border-strong bg-surface-overlay transition-colors group-hover:border-text-muted group-has-checked:border-accent group-has-checked:bg-accent group-has-focus-visible:ring-4 group-has-focus-visible:ring-accent/25"
    >
      <span
        class="absolute left-0.5 size-[1.125rem] rounded-full bg-text-secondary shadow-sm transition-all duration-200 group-has-checked:translate-x-5 group-has-checked:bg-on-accent group-active:w-6 group-has-checked:group-active:translate-x-3.5"
      />
    </span>

    <UiIcon
      v-else
      name="check"
      :size="14"
      aria-hidden="true"
      class="-ml-0.5 hidden stroke-3 group-has-checked:inline-block"
    />

    <span v-if="variant === 'chip'" :data-testid="`${testidPrefix}-txt`">{{ label }}</span>
    <span v-else class="flex flex-col">
      <span :data-testid="`${testidPrefix}-txt`" class="font-medium text-text-primary">{{
        label
      }}</span>
      <span v-if="description" class="text-text-muted">{{ description }}</span>
    </span>
  </label>
</template>
