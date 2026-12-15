<script setup lang="ts">
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { SubmissionView } from "../transformers/challenges.transformer";

/** One of my submissions: the photo (temporary link from the backend), the challenge, status, XP and date. */
const props = defineProps<{ submission: SubmissionView; testidPrefix: string }>();
</script>

<template>
  <UiCard
    :to="`/challenges/${props.submission.challengeId}`"
    :padded="false"
    :testid-prefix="props.testidPrefix"
  >
    <div class="aspect-video overflow-hidden rounded-t-card bg-surface-overlay">
      <img
        v-if="props.submission.photoUrl"
        :src="props.submission.photoUrl"
        alt=""
        loading="lazy"
        :data-testid="`${props.testidPrefix}-photo-misc`"
        class="size-full object-cover"
      />
      <span v-else class="flex size-full items-center justify-center text-text-muted">
        <UiIcon name="image" :size="32" />
      </span>
    </div>
    <div class="flex flex-col gap-2 p-4">
      <h3 :data-testid="`${props.testidPrefix}-title-txt`" class="truncate text-base font-semibold">
        {{ props.submission.challengeTitle }}
      </h3>
      <div class="flex flex-wrap items-center gap-2">
        <UiBadge tone="success" :testid-prefix="`${props.testidPrefix}-status`">{{
          props.submission.statusLabel
        }}</UiBadge>
        <UiBadge tone="warning" :testid-prefix="`${props.testidPrefix}-xp`">{{
          props.submission.xpLabel
        }}</UiBadge>
      </div>
      <p :data-testid="`${props.testidPrefix}-date-txt`" class="text-xs text-text-muted">
        {{ props.submission.submittedLabel }}
      </p>
    </div>
  </UiCard>
</template>
