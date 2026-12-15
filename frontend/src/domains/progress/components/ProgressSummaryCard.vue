<script setup lang="ts">
import { onMounted } from "vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiProgressBar from "~/shared/components/display/UiProgressBar.vue";
import { useProgressSummary } from "../composables/useProgressSummary";

/** Level, XP bar and streak at a glance; loads itself and links to the full page. */
const { view, load } = useProgressSummary();

onMounted(load);
</script>

<template>
  <UiCard v-if="view" to="/progress" testid-prefix="progress--summary-card">
    <div class="flex items-center justify-between gap-3">
      <div class="min-w-0">
        <p data-testid="progress--summary-card--level-txt" class="text-sm text-text-secondary">
          {{ view.levelLabel }}
        </p>
        <p data-testid="progress--summary-card--name-txt" class="truncate text-lg font-semibold">
          {{ view.levelName }}
        </p>
      </div>
      <p
        data-testid="progress--summary-card--streak-txt"
        class="flex shrink-0 items-center gap-1 text-sm font-medium text-warning"
      >
        <UiIcon name="flame" :size="18" />
        {{ view.streakLabel }}
      </p>
    </div>
    <UiProgressBar
      class="mt-3"
      :value="view.barValue"
      :max="view.barMax"
      :label="$t('progress.bar')"
      testid-prefix="progress--summary-card--bar"
    />
    <p data-testid="progress--summary-card--next-txt" class="mt-2 text-xs text-text-muted">
      {{ view.nextLevelLabel }}
    </p>
  </UiCard>
</template>
