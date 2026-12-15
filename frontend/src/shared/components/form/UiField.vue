<script setup lang="ts">
withDefaults(
  defineProps<{
    label: string;
    /** `id` of the control inside, so the label is clickable and read by assistive tech. */
    for: string;
    error?: string | null;
    hint?: string;
    testidPrefix?: string;
  }>(),
  { error: null, hint: undefined, testidPrefix: "field" },
);
</script>

<template>
  <div class="flex flex-col gap-1.5" :data-testid="`${testidPrefix}-misc`">
    <label
      :for="$props.for"
      :data-testid="`${testidPrefix}-label-txt`"
      class="text-sm font-medium text-text-secondary"
    >
      {{ label }}
    </label>
    <slot />
    <p
      v-if="error"
      role="alert"
      :data-testid="`${testidPrefix}-error-txt`"
      class="text-sm text-danger"
    >
      {{ error }}
    </p>
    <p v-else-if="hint" :data-testid="`${testidPrefix}-hint-txt`" class="text-xs text-text-muted">
      {{ hint }}
    </p>
  </div>
</template>
