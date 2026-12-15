<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import LessonCard from "../components/LessonCard.vue";
import LessonContinueList from "../components/LessonContinueList.vue";
import LessonFilters from "../components/LessonFilters.vue";
import { useLessonCatalogue } from "../composables/useLessonCatalogue";

const catalogue = useLessonCatalogue();
const {
  tab,
  tabs,
  filters,
  topicSelect,
  levelSelect,
  cards,
  hasMore,
  isLoading,
  hasError,
  isLoadingMore,
} = catalogue;
</script>

<template>
  <LayoutPage
    :title="$t('lessons.title')"
    :subtitle="$t('lessons.subtitle')"
    testid-prefix="lessons--page"
  >
    <LessonContinueList v-if="tab === 'all'" />

    <FeatureTabs v-model="tab" :tabs="tabs" testid-prefix="lessons--page--tabs" />

    <LessonFilters
      v-if="tab === 'all'"
      v-model:topic="filters.topic"
      v-model:level="filters.level"
      v-model:query="filters.q"
      :topics="topicSelect"
      :levels="levelSelect"
    />

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="cards.length === 0"
      :empty-title="
        tab === 'favorites' ? $t('lessons.empty.favorites') : $t('lessons.empty.catalog')
      "
      testid-prefix="lessons--page--state"
      @retry="catalogue.reload()"
    >
      <ul class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" data-testid="lessons--page--grid-misc">
        <li v-for="lesson in cards" :key="lesson.id">
          <LessonCard :lesson="lesson" :testid-prefix="`lessons--page--item-${lesson.id}`" />
        </li>
      </ul>
      <div v-if="hasMore" class="flex justify-center">
        <UiButton
          variant="secondary"
          :loading="isLoadingMore"
          testid-prefix="lessons--page--load-more"
          @click="catalogue.loadMore()"
        >
          {{ $t("generic.actions.loadMore") }}
        </UiButton>
      </div>
    </FeatureAsyncState>
  </LayoutPage>
</template>
