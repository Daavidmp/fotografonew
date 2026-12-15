<script setup lang="ts">
import { onMounted } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiEmptyState from "~/shared/components/feedback/UiEmptyState.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useCorrectionList } from "../composables/useCorrectionList";
import CorrectionCard from "./CorrectionCard.vue";

/** My latest corrections for the dashboard. It loads itself; an empty list invites to ask for the first one. */
const { recentViews, isLoadingRecent, hasRecentError, loadRecent } = useCorrectionList();

onMounted(loadRecent);
</script>

<template>
  <div data-testid="corrections--recent--list-misc" class="flex flex-col gap-3">
    <FeatureAsyncState
      :is-loading="isLoadingRecent"
      :has-error="hasRecentError"
      testid-prefix="corrections--recent--state"
      @retry="loadRecent"
    >
      <UiEmptyState
        v-if="recentViews.length === 0"
        icon="camera"
        :title="$t('corrections.recent.emptyTitle')"
        :description="$t('corrections.recent.emptyDescription')"
        testid-prefix="corrections--recent--empty"
      >
        <UiButton to="/corrections/new" size="sm" testid-prefix="corrections--recent--new">
          {{ $t("corrections.askNew") }}
        </UiButton>
      </UiEmptyState>
      <template v-else>
        <CorrectionCard
          v-for="correction in recentViews"
          :key="correction.id"
          :correction="correction"
          :testid-prefix="`corrections--recent--item-${correction.id}`"
        />
      </template>
    </FeatureAsyncState>
  </div>
</template>
