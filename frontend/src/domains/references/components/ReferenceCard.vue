<script setup lang="ts">
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { ReferenceCardView } from "../transformers/references.transformer";

/** One reference in a grid: image, kind, difficulty and favourite mark. The whole card links to the reference. */
const props = defineProps<{ reference: ReferenceCardView; testidPrefix: string }>();
</script>

<template>
  <UiCard
    :to="`/references/${props.reference.id}`"
    :padded="false"
    :testid-prefix="props.testidPrefix"
  >
    <div class="relative aspect-[4/3] overflow-hidden rounded-t-card bg-surface-overlay">
      <img
        :src="props.reference.imageUrl"
        :alt="props.reference.title"
        loading="lazy"
        :data-testid="`${props.testidPrefix}-image-misc`"
        class="size-full object-cover"
      />
      <span
        v-if="props.reference.favorite"
        :data-testid="`${props.testidPrefix}-favorite-misc`"
        :aria-label="$t('references.favorite.is')"
        class="absolute right-2 top-2 rounded-full bg-surface-page/80 p-1.5 text-danger"
      >
        <UiIcon name="heart" :size="16" filled />
      </span>
    </div>
    <div class="flex flex-col gap-2 p-4">
      <div class="flex flex-wrap gap-2">
        <UiBadge tone="accent" :testid-prefix="`${props.testidPrefix}-kind`">{{
          props.reference.kindLabel
        }}</UiBadge>
        <UiBadge :testid-prefix="`${props.testidPrefix}-difficulty`">{{
          props.reference.difficultyLabel
        }}</UiBadge>
      </div>
      <h3
        :data-testid="`${props.testidPrefix}-title-txt`"
        class="line-clamp-2 text-base font-semibold"
      >
        {{ props.reference.title }}
      </h3>
      <p
        :data-testid="`${props.testidPrefix}-description-txt`"
        class="line-clamp-2 text-sm text-text-secondary"
      >
        {{ props.reference.description }}
      </p>
    </div>
  </UiCard>
</template>
