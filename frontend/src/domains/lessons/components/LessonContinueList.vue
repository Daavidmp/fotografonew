<script setup lang="ts">
import { RouterLink } from "vue-router";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiProgressBar from "~/shared/components/display/UiProgressBar.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useContinueLessons } from "../composables/useContinueLessons";

/** "Keep watching": up to three lessons with their progress. Loads itself, so a dashboard just drops it in. */
const { cards, isLoading, hasError, reload } = useContinueLessons();
</script>

<template>
  <section class="flex flex-col gap-3" data-testid="lessons--continue--section-misc">
    <h2 data-testid="lessons--continue--title-txt" class="text-lg font-semibold">
      {{ $t("lessons.continue.title") }}
    </h2>
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      testid-prefix="lessons--continue--state"
      @retry="reload()"
    >
      <ul v-if="cards.length" class="flex flex-col gap-2">
        <li v-for="lesson in cards" :key="lesson.id">
          <RouterLink
            :to="`/lessons/${lesson.id}`"
            :data-testid="`lessons--continue--item-${lesson.id}-btn`"
            class="flex flex-col gap-2 rounded-card border border-border-subtle bg-surface-card p-3 hover:border-border-strong"
          >
            <span
              :data-testid="`lessons--continue--item-${lesson.id}-title-txt`"
              class="truncate text-sm font-medium"
            >
              {{ lesson.title }}
            </span>
            <UiProgressBar
              :value="lesson.progressPercent"
              :label="$t('lessons.progress', { percent: lesson.progressPercent })"
              :testid-prefix="`lessons--continue--item-${lesson.id}-progress`"
            />
          </RouterLink>
        </li>
      </ul>
      <div
        v-else
        class="flex flex-col items-start gap-3 rounded-card border border-dashed border-border-strong p-4 sm:flex-row sm:items-center sm:justify-between"
      >
        <p data-testid="lessons--continue--empty-txt" class="text-sm text-text-secondary">
          {{ $t("lessons.continue.empty") }}
        </p>
        <UiButton to="/lessons" size="sm" class="group" testid-prefix="lessons--continue--browse">
          {{ $t("lessons.continue.browse") }}
          <UiIcon
            name="arrow-right"
            :size="16"
            class="transition-transform group-hover:translate-x-0.5"
          />
        </UiButton>
      </div>
    </FeatureAsyncState>
  </section>
</template>
