<script setup lang="ts">
import { computed, ref } from "vue";
import { useRoute } from "vue-router";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import LessonChapterList from "../components/LessonChapterList.vue";
import LessonLockedPanel from "../components/LessonLockedPanel.vue";
import LessonPlayer from "../components/LessonPlayer.vue";
import { useLessonComplete } from "../composables/useLessonComplete";
import { useLessonDetail } from "../composables/useLessonDetail";
import { useLessonFavorite } from "../composables/useLessonFavorite";

const route = useRoute();
const lessonId = computed(() => String(route.params.id));
const { view, isLoading, hasError, reload } = useLessonDetail(lessonId);
const { complete, isLoading: isCompleting, earnedXp } = useLessonComplete();
const { setFavorite, isLoading: isTogglingFavorite } = useLessonFavorite();

const player = ref<InstanceType<typeof LessonPlayer> | null>(null);
</script>

<template>
  <LayoutPage :title="view?.title ?? ''" back-to="/lessons" testid-prefix="lessons--detail">
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      testid-prefix="lessons--detail--state"
      @retry="reload()"
    >
      <template v-if="view">
        <LessonLockedPanel v-if="view.locked || !view.videoUrl" />
        <LessonPlayer
          v-else
          ref="player"
          :lesson-id="view.id"
          :video-url="view.videoUrl"
          :poster="view.thumbnailUrl"
          :resume-seconds="view.resumeSeconds"
        />

        <div class="flex flex-wrap items-center gap-2">
          <UiBadge tone="accent" testid-prefix="lessons--detail--level">{{
            view.levelLabel
          }}</UiBadge>
          <UiBadge testid-prefix="lessons--detail--duration">{{ view.durationLabel }}</UiBadge>
          <UiBadge v-if="view.premium" tone="warning" testid-prefix="lessons--detail--premium">{{
            $t("lessons.premium")
          }}</UiBadge>
          <UiBadge
            v-for="(topic, index) in view.topics"
            :key="topic"
            :testid-prefix="`lessons--detail--topic-${index}`"
            >{{ topic }}</UiBadge
          >
        </div>

        <p data-testid="lessons--detail--description-txt" class="text-sm text-text-secondary">
          {{ view.description }}
        </p>

        <div class="flex flex-wrap items-center gap-3">
          <UiButton
            :variant="view.favorite ? 'secondary' : 'ghost'"
            :loading="isTogglingFavorite"
            testid-prefix="lessons--detail--favorite"
            @click="setFavorite(view.id, !view.favorite)"
          >
            <UiIcon name="heart" :size="18" :filled="view.favorite" />
            {{ view.favorite ? $t("lessons.favorite.remove") : $t("lessons.favorite.add") }}
          </UiButton>
          <UiButton
            v-if="!view.locked && !view.completed"
            :loading="isCompleting"
            testid-prefix="lessons--detail--complete"
            @click="complete(view.id)"
          >
            <UiIcon name="check" :size="18" />
            {{ $t("lessons.complete.button") }}
          </UiButton>
          <UiBadge
            v-else-if="view.completed"
            tone="success"
            testid-prefix="lessons--detail--completed"
          >
            {{ $t("lessons.completed") }}
          </UiBadge>
        </div>

        <p
          v-if="earnedXp !== null"
          role="status"
          data-testid="lessons--detail--xp-txt"
          class="rounded-card bg-success-soft px-4 py-3 text-sm text-success"
        >
          {{
            earnedXp > 0
              ? $t("lessons.complete.earned", { xp: earnedXp })
              : $t("lessons.complete.already")
          }}
        </p>

        <section v-if="view.chapters.length" class="flex flex-col gap-2">
          <h2 data-testid="lessons--detail--chapters-title-txt" class="text-lg font-semibold">
            {{ $t("lessons.chapters") }}
          </h2>
          <LessonChapterList
            :chapters="view.chapters"
            :disabled="view.locked"
            @seek="player?.seek($event)"
          />
        </section>
      </template>
    </FeatureAsyncState>
  </LayoutPage>
</template>
