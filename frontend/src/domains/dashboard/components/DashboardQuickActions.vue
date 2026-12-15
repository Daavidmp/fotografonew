<script setup lang="ts">
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { QuickAction } from "../transformers/dashboard.transformer";

defineProps<{ actions: QuickAction[] }>();
</script>

<template>
  <ul class="grid grid-cols-2 gap-3 sm:grid-cols-4" data-testid="dashboard--page--actions-misc">
    <li v-for="action in actions" :key="action.id">
      <UiCard :to="action.to" :testid-prefix="`dashboard--page--action-${action.id}`">
        <span class="flex h-full flex-col items-start gap-3">
          <span
            class="flex size-10 items-center justify-center rounded-control bg-accent-soft text-accent"
          >
            <UiIcon :name="action.icon" />
          </span>
          <span
            :data-testid="`dashboard--page--action-${action.id}-txt`"
            class="text-sm font-semibold"
            >{{ action.label }}</span
          >
        </span>
      </UiCard>
    </li>
  </ul>
</template>
