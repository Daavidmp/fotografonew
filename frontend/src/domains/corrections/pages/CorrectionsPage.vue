<script setup lang="ts">
import { onMounted } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import CorrectionHoursNotice from "../components/CorrectionHoursNotice.vue";
import CorrectionCard from "../components/CorrectionCard.vue";
import { useCorrectionList } from "../composables/useCorrectionList";

const { views, hasMore, isLoading, hasError, isLoadingMore, load, loadMore } = useCorrectionList();

onMounted(load);
</script>

<template>
  <LayoutPage
    :title="$t('corrections.title')"
    :subtitle="$t('corrections.subtitle')"
    testid-prefix="corrections--page"
  >
    <template #actions>
      <UiButton to="/corrections/new" testid-prefix="corrections--page--new">
        <UiIcon name="plus" :size="18" />
        {{ $t("corrections.askNew") }}
      </UiButton>
    </template>
    <CorrectionHoursNotice testid-prefix="corrections--page--hours" />

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="views.length === 0"
      :empty-title="$t('corrections.list.emptyTitle')"
      :empty-description="$t('corrections.list.emptyDescription')"
      testid-prefix="corrections--page--state"
      @retry="load"
    >
      <div class="grid gap-3 lg:grid-cols-2">
        <CorrectionCard
          v-for="correction in views"
          :key="correction.id"
          :correction="correction"
          :testid-prefix="`corrections--page--item-${correction.id}`"
        />
      </div>
      <div v-if="hasMore" class="flex justify-center">
        <UiButton
          variant="secondary"
          :loading="isLoadingMore"
          testid-prefix="corrections--page--more"
          @click="loadMore"
        >
          {{ $t("generic.actions.loadMore") }}
        </UiButton>
      </div>
    </FeatureAsyncState>
  </LayoutPage>
</template>
