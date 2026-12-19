<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import { useMyCourses } from "../composables/useMyCourses";
import LessonCard from "./LessonCard.vue";

/** "My courses" for the profile: finished lessons and the ones saved for later. Loads itself. */
const { tab, tabs, cards, isLoading, hasError, reload } = useMyCourses();
</script>

<template>
  <section class="flex flex-col gap-4" data-testid="lessons--my-courses--section-misc">
    <FeatureTabs v-model="tab" :tabs="tabs" testid-prefix="lessons--my-courses--tabs" />
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="cards.length === 0"
      :empty-title="
        tab === 'completed'
          ? $t('lessons.myCourses.empty.completed')
          : $t('lessons.myCourses.empty.saved')
      "
      testid-prefix="lessons--my-courses--state"
      @retry="reload()"
    >
      <ul
        class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
        data-testid="lessons--my-courses--grid-misc"
      >
        <li v-for="lesson in cards" :key="lesson.id">
          <LessonCard :lesson="lesson" :testid-prefix="`lessons--my-courses--item-${lesson.id}`" />
        </li>
      </ul>
    </FeatureAsyncState>
    <UiButton
      to="/lessons"
      variant="secondary"
      class="self-start"
      testid-prefix="lessons--my-courses--browse"
    >
      {{ $t("lessons.myCourses.browse") }}
    </UiButton>
  </section>
</template>
