<script setup lang="ts">
const model = defineModel<string>({ required: true });

withDefaults(
  defineProps<{
    id: string;
    type?: "text" | "email" | "password" | "search" | "url" | "number";
    placeholder?: string;
    autocomplete?: string;
    disabled?: boolean;
    invalid?: boolean;
    testidPrefix?: string;
  }>(),
  {
    type: "text",
    placeholder: undefined,
    autocomplete: undefined,
    disabled: false,
    invalid: false,
    testidPrefix: "input",
  },
);
</script>

<template>
  <input
    :id="id"
    v-model="model"
    :type="type"
    :placeholder="placeholder"
    :autocomplete="autocomplete"
    :disabled="disabled"
    :aria-invalid="invalid"
    :data-testid="`${testidPrefix}-input`"
    class="h-11 w-full rounded-control border bg-surface-card px-3.5 text-sm text-text-primary placeholder:text-text-muted focus:border-accent focus:outline-none disabled:opacity-50"
    :class="invalid ? 'border-danger' : 'border-border-strong'"
  />
</template>
