<script setup lang="ts">
import { onMounted } from "vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiProgressBar from "~/shared/components/display/UiProgressBar.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ProgressBadgeItem from "../components/ProgressBadgeItem.vue";
import ProgressXpList from "../components/ProgressXpList.vue";
import { useProgressSummary } from "../composables/useProgressSummary";
import { useXpHistory } from "../composables/useXpHistory";

const summary = useProgressSummary();
const history = useXpHistory();

onMounted(() => {
  summary.load();
  history.load();
});
</script>

<template>
  <LayoutPage
    :title="$t('progress.title')"
    :subtitle="$t('progress.subtitle')"
    testid-prefix="progress--page"
  >
    <FeatureAsyncState
      :is-loading="summary.isLoading.value && !summary.view.value"
      :has-error="summary.hasError.value && !summary.view.value"
      testid-prefix="progress--page--summary"
      @retry="summary.load"
    >
      <template v-if="summary.view.value">
        <div class="grid gap-4 sm:grid-cols-3">
          <UiCard class="sm:col-span-2" testid-prefix="progress--page--level">
            <p data-testid="progress--page--level-txt" class="text-sm text-text-secondary">
              {{ summary.view.value.levelLabel }}
            </p>
            <p data-testid="progress--page--level-name-txt" class="text-2xl font-bold">
              {{ summary.view.value.levelName }}
            </p>
            <UiProgressBar
              class="mt-4"
              :value="summary.view.value.barValue"
              :max="summary.view.value.barMax"
              :label="$t('progress.bar')"
              testid-prefix="progress--page--bar"
            />
            <p data-testid="progress--page--xp-txt" class="mt-3 text-sm font-medium">
              {{ summary.view.value.totalXpLabel }}
            </p>
            <p data-testid="progress--page--next-txt" class="text-xs text-text-muted">
              {{ summary.view.value.nextLevelLabel }}
            </p>
          </UiCard>
          <UiCard testid-prefix="progress--page--streak">
            <p class="text-sm text-text-secondary">{{ $t("progress.streakTitle") }}</p>
            <p
              data-testid="progress--page--streak-txt"
              class="mt-2 flex items-center gap-2 text-lg font-semibold text-warning"
            >
              <UiIcon name="flame" :size="24" />
              {{ summary.view.value.streakLabel }}
            </p>
          </UiCard>
        </div>

        <section class="flex flex-col gap-3">
          <h2 data-testid="progress--page--badges-title-txt" class="text-lg font-semibold">
            {{ $t("progress.badges.title") }}
          </h2>
          <p
            v-if="summary.view.value.earnedBadges.length === 0"
            data-testid="progress--page--badges-none-txt"
            class="text-sm text-text-muted"
          >
            {{ $t("progress.badges.none") }}
          </p>
          <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            <ProgressBadgeItem
              v-for="badge in summary.view.value.earnedBadges"
              :key="badge.code"
              :badge="badge"
            />
          </div>
          <template v-if="summary.view.value.pendingBadges.length > 0">
            <h3
              data-testid="progress--page--pending-title-txt"
              class="text-sm font-medium text-text-secondary"
            >
              {{ $t("progress.badges.pending") }}
            </h3>
            <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              <ProgressBadgeItem
                v-for="badge in summary.view.value.pendingBadges"
                :key="badge.code"
                :badge="badge"
              />
            </div>
          </template>
        </section>
      </template>
    </FeatureAsyncState>

    <section class="flex flex-col gap-3">
      <h2 data-testid="progress--page--history-title-txt" class="text-lg font-semibold">
        {{ $t("progress.history.title") }}
      </h2>
      <FeatureAsyncState
        :is-loading="history.isLoading.value"
        :has-error="history.hasError.value"
        :is-empty="history.entries.value.length === 0"
        :empty-title="$t('progress.history.empty')"
        testid-prefix="progress--page--history"
        @retry="history.load"
      >
        <ProgressXpList
          :entries="history.entries.value"
          :has-more="history.hasMore.value"
          :is-loading-more="history.isLoadingMore.value"
          @load-more="history.loadMore"
        />
      </FeatureAsyncState>
    </section>
  </LayoutPage>
</template>
