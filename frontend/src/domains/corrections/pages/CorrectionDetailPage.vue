<script setup lang="ts">
import { computed, onMounted, watch } from "vue";
import { useRoute } from "vue-router";
import { ChatOpenButton } from "~/domains/chat";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import CorrectionDeliverForm from "../components/CorrectionDeliverForm.vue";
import CorrectionPhotoMarks from "../components/CorrectionPhotoMarks.vue";
import { useCorrectionDetail } from "../composables/useCorrectionDetail";

const route = useRoute();
const id = computed(() => String(route.params.id));

const {
  view,
  abilities,
  studentName,
  correctorName,
  isLoading,
  hasError,
  load,
  cancel,
  isCancelling,
  suggestions,
  crop,
  deliveryErrors,
  placingIndex,
  draftMarkers,
  isDelivering,
  addSuggestion,
  removeSuggestion,
  placeOnPhoto,
  clearLocation,
  submitDelivery,
} = useCorrectionDetail(id);

const correctorMarkers = computed(() =>
  abilities.value.canDeliver ? draftMarkers.value : (view.value?.suggestionMarkers ?? []),
);

onMounted(load);
watch(id, load);
</script>

<template>
  <LayoutPage
    :title="$t('corrections.detail.title')"
    back-to="/corrections"
    testid-prefix="corrections--detail"
  >
    <FeatureAsyncState
      :is-loading="isLoading && !view"
      :has-error="hasError && !view"
      testid-prefix="corrections--detail--state"
      @retry="load"
    >
      <div v-if="view" class="grid gap-6 lg:grid-cols-2">
        <div class="flex flex-col gap-3">
          <CorrectionPhotoMarks
            :student-markers="view.studentMarkers"
            :corrector-markers="correctorMarkers"
            :crop="view.crop"
            :interactive="placingIndex !== null"
            testid-prefix="corrections--detail--marks"
            @place="placeOnPhoto($event.x, $event.y)"
          >
            <img
              v-if="view.photoUrl"
              :src="view.photoUrl"
              :alt="$t('corrections.detail.photoAlt')"
              data-testid="corrections--detail--photo-misc"
              class="block w-full"
            />
            <p
              v-else
              data-testid="corrections--detail--photo-deleted-txt"
              class="px-4 py-16 text-center text-sm text-text-muted"
            >
              {{ $t("corrections.detail.photoDeleted") }}
            </p>
          </CorrectionPhotoMarks>
          <p
            v-if="placingIndex !== null"
            data-testid="corrections--detail--placing-txt"
            class="rounded-control bg-accent-soft px-3 py-2 text-sm text-accent"
          >
            {{ $t("corrections.detail.placingHint") }}
          </p>
        </div>

        <div class="flex flex-col gap-4">
          <UiCard testid-prefix="corrections--detail--info">
            <div class="flex flex-wrap items-center gap-2">
              <UiBadge :tone="view.statusTone" testid-prefix="corrections--detail--status">{{
                view.statusLabel
              }}</UiBadge>
              <span data-testid="corrections--detail--date-txt" class="text-xs text-text-muted">{{
                view.requestedOn
              }}</span>
            </div>
            <dl class="mt-3 flex flex-col gap-1 text-sm">
              <div class="flex gap-2">
                <dt class="text-text-muted">{{ $t("corrections.detail.student") }}</dt>
                <dd data-testid="corrections--detail--student-txt">{{ studentName }}</dd>
              </div>
              <div v-if="correctorName" class="flex gap-2">
                <dt class="text-text-muted">{{ $t("corrections.detail.corrector") }}</dt>
                <dd data-testid="corrections--detail--corrector-txt">{{ correctorName }}</dd>
              </div>
            </dl>
            <p
              v-if="view.topicLabels.length"
              data-testid="corrections--detail--topics-txt"
              class="mt-3 text-sm text-text-secondary"
            >
              {{ view.topicLabels.join(" · ") }}
            </p>
            <p
              v-else
              data-testid="corrections--detail--topics-txt"
              class="mt-3 text-sm text-text-muted"
            >
              {{ $t("corrections.noTopics") }}
            </p>
            <p
              v-if="view.note"
              data-testid="corrections--detail--note-txt"
              class="mt-3 whitespace-pre-line text-sm"
            >
              {{ view.note }}
            </p>
          </UiCard>

          <UiCard v-if="view.suggestions.length" testid-prefix="corrections--detail--suggestions">
            <h2
              data-testid="corrections--detail--suggestions-title-txt"
              class="mb-3 text-base font-semibold"
            >
              {{ $t("corrections.detail.suggestions") }}
            </h2>
            <ol class="flex flex-col gap-3">
              <li
                v-for="suggestion in view.suggestions"
                :key="suggestion.position"
                class="flex gap-3"
              >
                <span
                  class="flex size-7 shrink-0 items-center justify-center rounded-full bg-success text-xs font-bold text-surface-page"
                >
                  {{ suggestion.position }}
                </span>
                <div class="min-w-0">
                  <p
                    :data-testid="`corrections--detail--suggestion-${suggestion.position}-title-txt`"
                    class="text-sm font-medium"
                  >
                    {{ suggestion.title }}
                  </p>
                  <p
                    v-if="suggestion.detail"
                    :data-testid="`corrections--detail--suggestion-${suggestion.position}-detail-txt`"
                    class="text-sm text-text-secondary"
                  >
                    {{ suggestion.detail }}
                  </p>
                </div>
              </li>
            </ol>
            <p
              v-if="view.crop"
              data-testid="corrections--detail--crop-txt"
              class="mt-3 text-xs text-text-muted"
            >
              {{ $t("corrections.detail.cropNote") }}
            </p>
          </UiCard>

          <div class="flex flex-wrap gap-3">
            <ChatOpenButton
              v-if="abilities.canChat"
              :correction-id="view.id"
              :label="$t('corrections.detail.openChat')"
              testid-prefix="corrections--detail--chat"
            />
            <UiButton
              v-if="abilities.canCancel"
              variant="danger"
              :loading="isCancelling"
              testid-prefix="corrections--detail--cancel"
              @click="cancel"
            >
              {{ $t("corrections.detail.cancel") }}
            </UiButton>
          </div>
        </div>
      </div>

      <CorrectionDeliverForm
        v-if="view && abilities.canDeliver"
        v-model:suggestions="suggestions"
        v-model:crop="crop"
        v-model:placing-index="placingIndex"
        :errors="deliveryErrors"
        :is-loading="isDelivering"
        testid-prefix="corrections--detail--deliver"
        @add="addSuggestion"
        @remove="removeSuggestion"
        @clear-location="clearLocation"
        @submit="submitDelivery"
      />
    </FeatureAsyncState>
  </LayoutPage>
</template>
