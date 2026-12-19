<script setup lang="ts">
import { onMounted } from "vue";
import { PhotoImage } from "~/domains/photos";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import CorrectionHoursNotice from "../components/CorrectionHoursNotice.vue";
import { useCorrectionQueue } from "../composables/useCorrectionQueue";

const {
  views,
  hasMore,
  tookTooLate,
  acceptingId,
  isLoading,
  hasError,
  isLoadingMore,
  load,
  loadMore,
  accept,
} = useCorrectionQueue();

onMounted(load);
</script>

<template>
  <LayoutPage
    :title="$t('corrections.queue.title')"
    :subtitle="$t('corrections.queue.subtitle')"
    testid-prefix="corrections--queue"
  >
    <CorrectionHoursNotice for-staff testid-prefix="corrections--queue--hours" />
    <p
      v-if="tookTooLate"
      role="alert"
      data-testid="corrections--queue--conflict-txt"
      class="rounded-control bg-warning-soft px-3 py-2 text-sm text-warning"
    >
      {{ $t("corrections.queue.conflict") }}
    </p>

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="views.length === 0"
      :empty-title="$t('corrections.queue.emptyTitle')"
      :empty-description="$t('corrections.queue.emptyDescription')"
      testid-prefix="corrections--queue--state"
      @retry="load"
    >
      <div class="grid gap-3 lg:grid-cols-2">
        <UiCard
          v-for="correction in views"
          :key="correction.id"
          :testid-prefix="`corrections--queue--item-${correction.id}`"
        >
          <div class="flex items-center gap-4">
            <div class="size-16 shrink-0 overflow-hidden rounded-control sm:size-20">
              <PhotoImage
                :photo-id="correction.photoId"
                :testid-prefix="`corrections--queue--item-${correction.id}-photo`"
              />
            </div>
            <div class="flex min-w-0 flex-1 flex-col gap-1.5">
              <div class="flex flex-wrap items-center gap-2">
                <UiBadge
                  :tone="correction.statusTone"
                  :testid-prefix="`corrections--queue--item-${correction.id}-status`"
                >
                  {{ correction.statusLabel }}
                </UiBadge>
                <span
                  :data-testid="`corrections--queue--item-${correction.id}-date-txt`"
                  class="text-xs text-text-muted"
                >
                  {{ correction.requestedOn }}
                </span>
              </div>
              <p
                :data-testid="`corrections--queue--item-${correction.id}-topics-txt`"
                class="truncate text-sm text-text-secondary"
              >
                {{
                  correction.topicLabels.length
                    ? correction.topicLabels.join(" · ")
                    : $t("corrections.noTopics")
                }}
              </p>
            </div>
            <UiButton
              size="sm"
              :loading="acceptingId === correction.id"
              :disabled="acceptingId !== null"
              :testid-prefix="`corrections--queue--item-${correction.id}-accept`"
              @click="accept(correction.id)"
            >
              {{ $t("corrections.queue.accept") }}
            </UiButton>
          </div>
        </UiCard>
      </div>
      <div v-if="hasMore" class="flex justify-center">
        <UiButton
          variant="secondary"
          :loading="isLoadingMore"
          testid-prefix="corrections--queue--more"
          @click="loadMore"
        >
          {{ $t("generic.actions.loadMore") }}
        </UiButton>
      </div>
    </FeatureAsyncState>
  </LayoutPage>
</template>
