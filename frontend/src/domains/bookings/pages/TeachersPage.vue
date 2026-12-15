<script setup lang="ts">
import { onMounted } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import TeacherCard from "../components/TeacherCard.vue";
import { useTeachers } from "../composables/useTeachers";

const { topic, topics, cards, hasMore, isLoading, hasError, load, loadMore } = useTeachers();

onMounted(load);
</script>

<template>
  <LayoutPage
    :title="$t('bookings.teachers.title')"
    :subtitle="$t('bookings.teachers.subtitle')"
    testid-prefix="teachers--page"
  >
    <div class="max-w-xs">
      <UiField
        :label="$t('bookings.teachers.filter')"
        for="teachers-topic"
        testid-prefix="teachers--page--topic"
      >
        <UiSelect
          id="teachers-topic"
          v-model="topic"
          :options="topics"
          testid-prefix="teachers--page--topic"
        />
      </UiField>
    </div>

    <FeatureAsyncState
      :is-loading="isLoading && cards.length === 0"
      :has-error="hasError && cards.length === 0"
      :is-empty="!isLoading && cards.length === 0"
      :empty-title="$t('bookings.teachers.empty')"
      testid-prefix="teachers--page--state"
      @retry="load"
    >
      <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" data-testid="teachers--page--list-misc">
        <TeacherCard v-for="card in cards" :key="card.id" :teacher="card" />
      </div>
      <div v-if="hasMore" class="flex justify-center">
        <UiButton
          variant="secondary"
          :loading="isLoading"
          testid-prefix="teachers--page--load-more"
          @click="loadMore"
        >
          {{ $t("generic.actions.loadMore") }}
        </UiButton>
      </div>
    </FeatureAsyncState>
  </LayoutPage>
</template>
