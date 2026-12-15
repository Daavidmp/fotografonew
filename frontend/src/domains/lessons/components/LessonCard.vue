<script setup lang="ts">
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiProgressBar from "~/shared/components/display/UiProgressBar.vue";
import type { LessonCardView } from "../transformers/lessons.transformer";

/** One lesson in a grid: thumbnail, lock, level, duration and watch progress. The whole card links to the lesson. */
const props = defineProps<{ lesson: LessonCardView; testidPrefix: string }>();
</script>

<template>
  <UiCard :to="`/lessons/${props.lesson.id}`" :padded="false" :testid-prefix="props.testidPrefix">
    <div class="relative aspect-video overflow-hidden rounded-t-card bg-surface-overlay">
      <img
        v-if="props.lesson.thumbnailUrl"
        :src="props.lesson.thumbnailUrl"
        alt=""
        loading="lazy"
        :data-testid="`${props.testidPrefix}-thumbnail-misc`"
        class="size-full object-cover"
      />
      <span v-else class="flex size-full items-center justify-center text-text-muted">
        <UiIcon name="video" :size="32" />
      </span>
      <span
        v-if="props.lesson.locked"
        :data-testid="`${props.testidPrefix}-lock-misc`"
        :aria-label="$t('lessons.locked.badge')"
        class="absolute inset-0 flex items-center justify-center bg-surface-page/70 text-text-primary"
      >
        <UiIcon name="lock" :size="32" />
      </span>
      <span
        :data-testid="`${props.testidPrefix}-duration-txt`"
        class="absolute bottom-2 right-2 rounded-control bg-surface-page/80 px-2 py-0.5 text-xs font-medium"
      >
        {{ props.lesson.durationLabel }}
      </span>
    </div>
    <div class="flex flex-col gap-2 p-4">
      <div class="flex flex-wrap items-center gap-2">
        <UiBadge tone="accent" :testid-prefix="`${props.testidPrefix}-level`">{{
          props.lesson.levelLabel
        }}</UiBadge>
        <UiBadge
          v-if="props.lesson.premium"
          tone="warning"
          :testid-prefix="`${props.testidPrefix}-premium`"
        >
          {{ $t("lessons.premium") }}
        </UiBadge>
        <UiBadge
          v-if="props.lesson.completed"
          tone="success"
          :testid-prefix="`${props.testidPrefix}-completed`"
        >
          {{ $t("lessons.completed") }}
        </UiBadge>
        <UiIcon
          v-if="props.lesson.favorite"
          name="heart"
          :size="16"
          filled
          class="ml-auto text-danger"
        />
      </div>
      <h3
        :data-testid="`${props.testidPrefix}-title-txt`"
        class="line-clamp-2 text-base font-semibold"
      >
        {{ props.lesson.title }}
      </h3>
      <p
        :data-testid="`${props.testidPrefix}-description-txt`"
        class="line-clamp-2 text-sm text-text-secondary"
      >
        {{ props.lesson.description }}
      </p>
      <UiProgressBar
        v-if="props.lesson.progressPercent > 0"
        :value="props.lesson.progressPercent"
        :label="$t('lessons.progress', { percent: props.lesson.progressPercent })"
        :testid-prefix="`${props.testidPrefix}-progress`"
      />
    </div>
  </UiCard>
</template>
