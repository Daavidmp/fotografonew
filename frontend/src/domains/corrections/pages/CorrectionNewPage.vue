<script setup lang="ts">
import { PhotoImage, PhotoPicker } from "~/domains/photos";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiTextarea from "~/shared/components/form/UiTextarea.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import CorrectionHoursNotice from "../components/CorrectionHoursNotice.vue";
import CorrectionPhotoMarks from "../components/CorrectionPhotoMarks.vue";
import { useCorrectionRequest } from "../composables/useCorrectionRequest";
import { MAX_MARKS, MAX_NOTE_LENGTH } from "../transformers/corrections.transformer";

const {
  photo,
  values,
  topics,
  photoMissing,
  quotaMessage,
  isLoading,
  setPhoto,
  toggleTopic,
  addMark,
  removeMark,
  submit,
} = useCorrectionRequest();
</script>

<template>
  <LayoutPage
    :title="$t('corrections.new.title')"
    :subtitle="$t('corrections.new.subtitle')"
    back-to="/corrections"
    testid-prefix="corrections--new"
  >
    <CorrectionHoursNotice testid-prefix="corrections--new--hours" />
    <form class="flex flex-col gap-6" novalidate @submit.prevent="submit">
      <UiCard testid-prefix="corrections--new--photo">
        <h2 data-testid="corrections--new--photo-title-txt" class="mb-3 text-base font-semibold">
          {{ $t("corrections.new.photo") }}
        </h2>
        <CorrectionPhotoMarks
          v-if="photo"
          interactive
          :ratio="photo.width / photo.height"
          :student-markers="
            values.marks.map((mark, index) => ({ label: String(index + 1), ...mark }))
          "
          class="mb-3 max-h-[70vh] max-w-2xl"
          testid-prefix="corrections--new--marks"
          @place="addMark($event.x, $event.y)"
        >
          <PhotoImage :photo-id="photo.id" testid-prefix="corrections--new--photo-image" />
        </CorrectionPhotoMarks>
        <PhotoPicker
          :label="photo ? $t('corrections.new.changePhoto') : undefined"
          testid-prefix="corrections--new--picker"
          @uploaded="setPhoto"
        />
        <p
          v-if="photoMissing"
          role="alert"
          data-testid="corrections--new--photo-error-txt"
          class="mt-2 text-sm text-danger"
        >
          {{ $t("corrections.new.photoRequired") }}
        </p>
      </UiCard>

      <UiCard v-if="photo" testid-prefix="corrections--new--marks-card">
        <h2 data-testid="corrections--new--marks-title-txt" class="text-base font-semibold">
          {{ $t("corrections.new.marks") }}
        </h2>
        <p data-testid="corrections--new--marks-hint-txt" class="mt-1 text-sm text-text-secondary">
          {{ $t("corrections.new.marksHint", { max: MAX_MARKS }) }}
        </p>
        <ul class="mt-3 flex flex-wrap gap-2">
          <li v-for="(mark, index) in values.marks" :key="index">
            <UiButton
              size="sm"
              variant="secondary"
              :testid-prefix="`corrections--new--mark-${index + 1}-remove`"
              @click="removeMark(index)"
            >
              {{ $t("corrections.new.removeMark", { n: index + 1 }) }}
            </UiButton>
          </li>
        </ul>
      </UiCard>

      <UiCard testid-prefix="corrections--new--topics-card">
        <h2 data-testid="corrections--new--topics-title-txt" class="text-base font-semibold">
          {{ $t("corrections.new.topics") }}
        </h2>
        <p data-testid="corrections--new--topics-hint-txt" class="mt-1 text-sm text-text-secondary">
          {{ $t("corrections.new.topicsHint") }}
        </p>
        <div
          class="mt-3 flex flex-wrap gap-2"
          data-testid="corrections--new--topics-tags"
          role="group"
        >
          <button
            v-for="topic in topics"
            :key="topic.id"
            type="button"
            :aria-pressed="values.topics.includes(topic.id)"
            :data-testid="`corrections--new--topic-${topic.id}-btn`"
            class="rounded-full border px-3.5 py-1.5 text-sm transition-colors"
            :class="
              values.topics.includes(topic.id)
                ? 'border-accent bg-accent-soft text-accent'
                : 'border-border-strong text-text-secondary hover:bg-surface-raised'
            "
            @click="toggleTopic(topic.id)"
          >
            {{ topic.label }}
          </button>
        </div>
      </UiCard>

      <UiCard testid-prefix="corrections--new--note-card">
        <UiField
          for="correction-note"
          :label="$t('corrections.new.note')"
          :hint="$t('corrections.new.noteHint', { max: MAX_NOTE_LENGTH })"
          testid-prefix="corrections--new--note"
        >
          <UiTextarea
            id="correction-note"
            v-model="values.note"
            :maxlength="MAX_NOTE_LENGTH"
            testid-prefix="corrections--new--note"
          />
        </UiField>
      </UiCard>

      <div
        v-if="quotaMessage"
        role="alert"
        data-testid="corrections--new--quota-misc"
        class="flex flex-col gap-2 rounded-card bg-warning-soft px-4 py-3 text-sm text-warning sm:flex-row sm:items-center sm:justify-between"
      >
        <p data-testid="corrections--new--quota-txt">{{ quotaMessage }}</p>
        <UiButton to="/plans" size="sm" testid-prefix="corrections--new--quota-plans">{{
          $t("corrections.new.seePlans")
        }}</UiButton>
      </div>

      <UiButton
        type="submit"
        size="lg"
        block
        :loading="isLoading"
        testid-prefix="corrections--new--submit"
      >
        {{ $t("corrections.new.submit") }}
      </UiButton>
    </form>
  </LayoutPage>
</template>
