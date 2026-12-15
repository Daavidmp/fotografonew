<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ChallengeCard from "../components/ChallengeCard.vue";
import ChallengeDailyCard from "../components/ChallengeDailyCard.vue";
import ChallengeSubmissionCard from "../components/ChallengeSubmissionCard.vue";
import { useChallengeCatalogue } from "../composables/useChallengeCatalogue";

const catalogue = useChallengeCatalogue();
const {
  tab,
  tabs,
  category,
  categoryOptions,
  cards,
  submissions,
  hasMore,
  isLoading,
  hasError,
  isLoadingMore,
} = catalogue;
</script>

<template>
  <LayoutPage
    :title="$t('challenges.title')"
    :subtitle="$t('challenges.subtitle')"
    testid-prefix="challenges--page"
  >
    <ChallengeDailyCard v-if="tab === 'all'" />

    <FeatureTabs v-model="tab" :tabs="tabs" testid-prefix="challenges--page--tabs" />

    <UiField
      v-if="tab === 'all'"
      :label="$t('challenges.filters.category')"
      for="challenges-filter-category"
      testid-prefix="challenges--page--category-field"
    >
      <UiSelect
        id="challenges-filter-category"
        v-model="category"
        :options="categoryOptions"
        testid-prefix="challenges--page--category"
      />
    </UiField>

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="(tab === 'mine' ? submissions : cards).length === 0"
      :empty-title="tab === 'mine' ? $t('challenges.empty.mine') : $t('challenges.empty.catalog')"
      testid-prefix="challenges--page--state"
      @retry="catalogue.reload()"
    >
      <ul
        v-if="tab === 'mine'"
        class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
        data-testid="challenges--page--submissions-misc"
      >
        <li v-for="submission in submissions" :key="submission.id">
          <ChallengeSubmissionCard
            :submission="submission"
            :testid-prefix="`challenges--page--submission-${submission.id}`"
          />
        </li>
      </ul>
      <ul
        v-else
        class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
        data-testid="challenges--page--grid-misc"
      >
        <li v-for="challenge in cards" :key="challenge.id">
          <ChallengeCard
            :challenge="challenge"
            :testid-prefix="`challenges--page--item-${challenge.id}`"
          />
        </li>
      </ul>
      <div v-if="hasMore" class="flex justify-center">
        <UiButton
          variant="secondary"
          :loading="isLoadingMore"
          testid-prefix="challenges--page--load-more"
          @click="catalogue.loadMore()"
        >
          {{ $t("generic.actions.loadMore") }}
        </UiButton>
      </div>
    </FeatureAsyncState>
  </LayoutPage>
</template>
