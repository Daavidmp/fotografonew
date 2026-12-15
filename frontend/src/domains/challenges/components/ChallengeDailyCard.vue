<script setup lang="ts">
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useChallengeDaily } from "../composables/useChallengeDaily";

/** Today's challenge as a card linking to it. Loads itself, so a dashboard just drops it in. */
const { card, isLoading, isMissing, hasError, reload } = useChallengeDaily();
</script>

<template>
  <section class="flex flex-col gap-3" data-testid="challenges--daily--section-misc">
    <h2 data-testid="challenges--daily--title-txt" class="text-lg font-semibold">
      {{ $t("challenges.daily.title") }}
    </h2>
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      testid-prefix="challenges--daily--state"
      @retry="reload()"
    >
      <UiCard v-if="card" :to="`/challenges/${card.id}`" testid-prefix="challenges--daily--card">
        <div class="flex items-start gap-3">
          <span
            class="flex size-10 shrink-0 items-center justify-center rounded-full bg-accent-soft text-accent"
          >
            <UiIcon name="target" :size="20" />
          </span>
          <div class="flex min-w-0 flex-col gap-1">
            <p
              data-testid="challenges--daily--challenge-title-txt"
              class="truncate text-base font-semibold"
            >
              {{ card.title }}
            </p>
            <div class="flex flex-wrap gap-2">
              <UiBadge tone="warning" testid-prefix="challenges--daily--xp">{{
                card.xpLabel
              }}</UiBadge>
              <UiBadge
                v-if="card.submitted"
                tone="success"
                testid-prefix="challenges--daily--submitted"
              >
                {{ $t("challenges.submitted") }}
              </UiBadge>
            </div>
          </div>
        </div>
      </UiCard>
      <p
        v-else-if="isMissing"
        data-testid="challenges--daily--empty-txt"
        class="text-sm text-text-secondary"
      >
        {{ $t("challenges.daily.empty") }}
      </p>
    </FeatureAsyncState>
  </section>
</template>
