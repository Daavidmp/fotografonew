<script setup lang="ts">
import { PhotoImage } from "~/domains/photos";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import type { CorrectionSummaryView } from "../transformers/corrections.transformer";

/** One row of a correction list: thumbnail, status, topics and date. The whole card links to the detail. */
const props = withDefaults(
  defineProps<{ correction: CorrectionSummaryView; testidPrefix?: string }>(),
  {
    testidPrefix: "correction-card",
  },
);
</script>

<template>
  <UiCard :to="`/corrections/${props.correction.id}`" :testid-prefix="props.testidPrefix">
    <div class="flex items-center gap-4">
      <div class="size-16 shrink-0 overflow-hidden rounded-control sm:size-20">
        <PhotoImage
          :photo-id="props.correction.photoId"
          :testid-prefix="`${props.testidPrefix}-photo`"
        />
      </div>
      <div class="flex min-w-0 flex-1 flex-col gap-1.5">
        <div class="flex flex-wrap items-center gap-2">
          <UiBadge
            :tone="props.correction.statusTone"
            :testid-prefix="`${props.testidPrefix}-status`"
          >
            {{ props.correction.statusLabel }}
          </UiBadge>
          <span :data-testid="`${props.testidPrefix}-date-txt`" class="text-xs text-text-muted">
            {{ props.correction.requestedOn }}
          </span>
        </div>
        <p
          v-if="props.correction.topicLabels.length"
          :data-testid="`${props.testidPrefix}-topics-txt`"
          class="truncate text-sm text-text-secondary"
        >
          {{ props.correction.topicLabels.join(" · ") }}
        </p>
        <p v-else :data-testid="`${props.testidPrefix}-topics-txt`" class="text-sm text-text-muted">
          {{ $t("corrections.noTopics") }}
        </p>
      </div>
    </div>
  </UiCard>
</template>
