<script setup lang="ts">
const model = defineModel<string>({ required: true });

withDefaults(
  defineProps<{
    id: string;
    rows?: number;
    maxlength?: number;
    placeholder?: string;
    disabled?: boolean;
    invalid?: boolean;
    testidPrefix?: string;
  }>(),
  {
    rows: 4,
    maxlength: undefined,
    placeholder: undefined,
    disabled: false,
    invalid: false,
    testidPrefix: "textarea",
  },
);
</script>

<template>
  <textarea
    :id="id"
    v-model="model"
    :rows="rows"
    :maxlength="maxlength"
    :placeholder="placeholder"
    :disabled="disabled"
    :aria-invalid="invalid"
    :data-testid="`${testidPrefix}-input`"
    class="w-full resize-y rounded-control border bg-surface-card px-3.5 py-3 text-sm text-text-primary placeholder:text-text-muted focus:border-accent focus:outline-none disabled:opacity-50"
    :class="invalid ? 'border-danger' : 'border-border-strong'"
  />
</template>
