<script setup lang="ts">
import { computed } from "vue";
import { useRoute } from "vue-router";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ChallengeSubmitForm from "../components/ChallengeSubmitForm.vue";
import ChallengeTipList from "../components/ChallengeTipList.vue";
import { useChallengeDetail } from "../composables/useChallengeDetail";

const route = useRoute();
const challengeId = computed(() => String(route.params.id));
const { view, isLoading, hasError, reload } = useChallengeDetail(challengeId);
</script>

<template>
  <LayoutPage :title="view?.title ?? ''" back-to="/challenges" testid-prefix="challenges--detail">
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      testid-prefix="challenges--detail--state"
      @retry="reload()"
    >
      <template v-if="view">
        <img
          v-if="view.thumbnailUrl"
          :src="view.thumbnailUrl"
          alt=""
          loading="lazy"
          data-testid="challenges--detail--thumbnail-misc"
          class="aspect-video w-full rounded-card object-cover"
        />
        <div class="flex flex-wrap items-center gap-2">
          <UiBadge tone="accent" testid-prefix="challenges--detail--category">{{
            view.categoryLabel
          }}</UiBadge>
          <UiBadge tone="warning" testid-prefix="challenges--detail--xp">{{
            view.xpLabel
          }}</UiBadge>
          <UiBadge v-if="view.minutesLabel" testid-prefix="challenges--detail--minutes">{{
            view.minutesLabel
          }}</UiBadge>
          <UiBadge
            v-if="view.submitted"
            tone="success"
            testid-prefix="challenges--detail--submitted"
            >{{ $t("challenges.submitted") }}</UiBadge
          >
        </div>
        <p data-testid="challenges--detail--description-txt" class="text-sm text-text-secondary">
          {{ view.description }}
        </p>

        <UiButton
          v-if="view.lessonId"
          variant="secondary"
          :to="`/lessons/${view.lessonId}`"
          testid-prefix="challenges--detail--lesson"
        >
          <UiIcon name="video" :size="18" />
          {{ $t("challenges.lesson") }}
        </UiButton>

        <section v-if="view.tips.length" class="flex flex-col gap-3">
          <h2 data-testid="challenges--detail--tips-title-txt" class="text-lg font-semibold">
            {{ $t("challenges.tips") }}
          </h2>
          <ChallengeTipList :tips="view.tips" />
        </section>

        <p
          v-if="view.locked"
          role="status"
          data-testid="challenges--detail--locked-txt"
          class="flex items-center gap-2 rounded-card bg-warning-soft px-4 py-3 text-sm text-warning"
        >
          <UiIcon name="lock" :size="18" />
          {{ view.requiredLevelLabel }}
        </p>
        <ChallengeSubmitForm v-else :challenge-id="view.id" :already-submitted="view.submitted" />
      </template>
    </FeatureAsyncState>
  </LayoutPage>
</template>
