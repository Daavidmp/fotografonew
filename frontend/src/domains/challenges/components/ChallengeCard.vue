<script setup lang="ts">
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { ChallengeCardView } from "../transformers/challenges.transformer";

/** One challenge in a grid: category, XP, padlock with the level required, and whether it was already sent. */
const props = defineProps<{ challenge: ChallengeCardView; testidPrefix: string }>();
</script>

<template>
  <UiCard :to="`/challenges/${props.challenge.id}`" :testid-prefix="props.testidPrefix">
    <div class="flex h-full flex-col gap-3" :class="{ 'opacity-70': props.challenge.locked }">
      <img
        v-if="props.challenge.thumbnailUrl"
        :src="props.challenge.thumbnailUrl"
        alt=""
        loading="lazy"
        :data-testid="`${props.testidPrefix}-thumbnail-misc`"
        class="aspect-video w-full rounded-control object-cover"
      />
      <div class="flex flex-wrap items-center gap-2">
        <UiBadge tone="accent" :testid-prefix="`${props.testidPrefix}-category`">{{
          props.challenge.categoryLabel
        }}</UiBadge>
        <UiBadge tone="warning" :testid-prefix="`${props.testidPrefix}-xp`">{{
          props.challenge.xpLabel
        }}</UiBadge>
        <UiBadge
          v-if="props.challenge.submitted"
          tone="success"
          :testid-prefix="`${props.testidPrefix}-submitted`"
        >
          <UiIcon name="check" :size="12" />
          {{ $t("challenges.submitted") }}
        </UiBadge>
      </div>
      <h3 :data-testid="`${props.testidPrefix}-title-txt`" class="text-base font-semibold">
        {{ props.challenge.title }}
      </h3>
      <p
        :data-testid="`${props.testidPrefix}-description-txt`"
        class="line-clamp-3 text-sm text-text-secondary"
      >
        {{ props.challenge.description }}
      </p>
      <p
        v-if="props.challenge.locked"
        :data-testid="`${props.testidPrefix}-locked-txt`"
        class="mt-auto flex items-center gap-1.5 text-sm text-text-muted"
      >
        <UiIcon name="lock" :size="16" />
        {{ props.challenge.requiredLevelLabel }}
      </p>
    </div>
  </UiCard>
</template>
