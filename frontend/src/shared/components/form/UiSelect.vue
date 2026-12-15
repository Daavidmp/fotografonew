<script setup lang="ts">
const model = defineModel<string>({ required: true });

withDefaults(
  defineProps<{
    id: string;
    /** Already-resolved `{ id, label }` pairs. */
    options: OptionsCollection;
    disabled?: boolean;
    testidPrefix?: string;
  }>(),
  { disabled: false, testidPrefix: "select" },
);
</script>

<template>
  <select
    :id="id"
    v-model="model"
    :disabled="disabled"
    :data-testid="`${testidPrefix}-select`"
    class="h-11 w-full rounded-control border border-border-strong bg-surface-card px-3 text-sm text-text-primary focus:border-accent focus:outline-none disabled:opacity-50"
  >
    <option v-for="option in options" :key="option.id" :value="option.id">
      {{ option.label }}
    </option>
  </select>
</template>
