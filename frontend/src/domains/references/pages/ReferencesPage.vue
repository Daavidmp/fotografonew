<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ReferenceCard from "../components/ReferenceCard.vue";
import { useReferenceCatalogue } from "../composables/useReferenceCatalogue";

const catalogue = useReferenceCatalogue();
const {
  tab,
  tabs,
  filters,
  kindOptions,
  difficultyOptions,
  cards,
  hasMore,
  isLoading,
  hasError,
  isLoadingMore,
} = catalogue;
</script>

<template>
  <LayoutPage
    :title="$t('references.title')"
    :subtitle="$t('references.subtitle')"
    testid-prefix="references--page"
  >
    <FeatureTabs v-model="tab" :tabs="tabs" testid-prefix="references--page--tabs" />

    <div v-if="tab === 'all'" class="grid gap-3 sm:grid-cols-2">
      <UiField
        :label="$t('references.filters.kind')"
        for="references-filter-kind"
        testid-prefix="references--page--kind-field"
      >
        <UiSelect
          id="references-filter-kind"
          v-model="filters.kind"
          :options="kindOptions"
          testid-prefix="references--page--kind"
        />
      </UiField>
      <UiField
        :label="$t('references.filters.difficulty')"
        for="references-filter-difficulty"
        testid-prefix="references--page--difficulty-field"
      >
        <UiSelect
          id="references-filter-difficulty"
          v-model="filters.difficulty"
          :options="difficultyOptions"
          testid-prefix="references--page--difficulty"
        />
      </UiField>
    </div>

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="cards.length === 0"
      :empty-title="
        tab === 'favorites' ? $t('references.empty.favorites') : $t('references.empty.catalog')
      "
      testid-prefix="references--page--state"
      @retry="catalogue.reload()"
    >
      <ul
        class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
        data-testid="references--page--grid-misc"
      >
        <li v-for="reference in cards" :key="reference.id">
          <ReferenceCard
            :reference="reference"
            :testid-prefix="`references--page--item-${reference.id}`"
          />
        </li>
      </ul>
      <div v-if="hasMore" class="flex justify-center">
        <UiButton
          variant="secondary"
          :loading="isLoadingMore"
          testid-prefix="references--page--load-more"
          @click="catalogue.loadMore()"
        >
          {{ $t("generic.actions.loadMore") }}
        </UiButton>
      </div>
    </FeatureAsyncState>
  </LayoutPage>
</template>
