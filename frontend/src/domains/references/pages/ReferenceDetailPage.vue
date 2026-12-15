<script setup lang="ts">
import { computed } from "vue";
import { useRoute } from "vue-router";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ReferenceAttemptForm from "../components/ReferenceAttemptForm.vue";
import ReferenceAttemptList from "../components/ReferenceAttemptList.vue";
import ReferenceGuideList from "../components/ReferenceGuideList.vue";
import { useReferenceDetail } from "../composables/useReferenceDetail";
import { useReferenceFavorite } from "../composables/useReferenceFavorite";

const route = useRoute();
const referenceId = computed(() => String(route.params.id));
const { view, attempts, isLoading, hasError, reload, reloadAttempts } =
  useReferenceDetail(referenceId);
const { setFavorite, isLoading: isTogglingFavorite } = useReferenceFavorite();
</script>

<template>
  <LayoutPage :title="view?.title ?? ''" back-to="/references" testid-prefix="references--detail">
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      testid-prefix="references--detail--state"
      @retry="reload()"
    >
      <template v-if="view">
        <img
          :src="view.imageUrl"
          :alt="view.title"
          loading="lazy"
          data-testid="references--detail--image-misc"
          class="max-h-[32rem] w-full rounded-card object-contain bg-surface-card"
        />
        <div class="flex flex-wrap items-center gap-2">
          <UiBadge tone="accent" testid-prefix="references--detail--kind">{{
            view.kindLabel
          }}</UiBadge>
          <UiBadge testid-prefix="references--detail--difficulty">{{
            view.difficultyLabel
          }}</UiBadge>
          <UiButton
            class="ml-auto"
            :variant="view.favorite ? 'secondary' : 'ghost'"
            :loading="isTogglingFavorite"
            testid-prefix="references--detail--favorite"
            @click="setFavorite(view.id, !view.favorite)"
          >
            <UiIcon name="heart" :size="18" :filled="view.favorite" />
            {{ view.favorite ? $t("references.favorite.remove") : $t("references.favorite.add") }}
          </UiButton>
        </div>
        <p data-testid="references--detail--description-txt" class="text-sm text-text-secondary">
          {{ view.description }}
        </p>

        <section v-if="view.guideGroups.length" class="flex flex-col gap-3">
          <h2 data-testid="references--detail--guides-title-txt" class="text-lg font-semibold">
            {{ $t("references.guides") }}
          </h2>
          <ReferenceGuideList :groups="view.guideGroups" />
        </section>

        <ReferenceAttemptForm :reference-id="view.id" @sent="reloadAttempts()" />

        <section v-if="attempts.length" class="flex flex-col gap-3">
          <h2 data-testid="references--detail--attempts-title-txt" class="text-lg font-semibold">
            {{ $t("references.attempts") }}
          </h2>
          <ReferenceAttemptList :attempts="attempts" />
        </section>
      </template>
    </FeatureAsyncState>
  </LayoutPage>
</template>
