<script setup lang="ts">
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { BadgeView } from "../transformers/progress.transformer";

defineProps<{ badge: BadgeView }>();
</script>

<template>
  <UiCard :testid-prefix="`progress--badge-${badge.code}`">
    <div class="flex items-start gap-3" :class="{ 'opacity-50': !badge.earned }">
      <span
        class="flex size-10 shrink-0 items-center justify-center rounded-full"
        :class="badge.earned ? 'bg-accent-soft text-accent' : 'bg-surface-overlay text-text-muted'"
      >
        <UiIcon :name="badge.icon" :size="20" />
      </span>
      <div class="min-w-0">
        <p :data-testid="`progress--badge-${badge.code}-name-txt`" class="text-sm font-semibold">
          {{ badge.name }}
        </p>
        <p
          :data-testid="`progress--badge-${badge.code}-description-txt`"
          class="text-xs text-text-secondary"
        >
          {{ badge.description }}
        </p>
        <p
          v-if="badge.earned"
          :data-testid="`progress--badge-${badge.code}-date-txt`"
          class="mt-1 text-xs text-text-muted"
        >
          {{ badge.earnedLabel }}
        </p>
      </div>
    </div>
  </UiCard>
</template>
