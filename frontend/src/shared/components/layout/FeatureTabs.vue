<script setup lang="ts">
const model = defineModel<string>({ required: true });

withDefaults(
  defineProps<{
    tabs: OptionsCollection;
    testidPrefix?: string;
  }>(),
  { testidPrefix: "tabs" },
);
</script>

<template>
  <div
    role="tablist"
    :data-testid="`${testidPrefix}-misc`"
    class="flex gap-1 overflow-x-auto rounded-control bg-surface-card p-1"
  >
    <button
      v-for="tab in tabs"
      :key="tab.id"
      type="button"
      role="tab"
      :aria-selected="model === tab.id"
      :data-testid="`${testidPrefix}-${tab.id}-btn`"
      class="whitespace-nowrap rounded-[0.6rem] px-4 py-2 text-sm font-medium transition-colors"
      :class="
        model === tab.id
          ? 'bg-surface-overlay text-text-primary'
          : 'text-text-muted hover:text-text-primary'
      "
      @click="model = tab.id"
    >
      {{ tab.label }}
    </button>
  </div>
</template>
