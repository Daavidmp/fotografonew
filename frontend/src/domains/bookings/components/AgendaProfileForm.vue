<script setup lang="ts">
import { onMounted } from "vue";
import { useI18n } from "vue-i18n";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import UiTextarea from "~/shared/components/form/UiTextarea.vue";
import { useAgendaProfile } from "../composables/useAgendaProfile";
import { TOPIC_CODES } from "../transformers/teachers.transformer";

const { t } = useI18n({ useScope: "global" });
const {
  values,
  fieldErrors,
  saved,
  isLoading,
  hasError,
  load,
  isSaving,
  saveError,
  submit,
  toggleTopic,
} = useAgendaProfile();

onMounted(load);
</script>

<template>
  <FeatureAsyncState
    :is-loading="isLoading"
    :has-error="hasError"
    testid-prefix="agenda--profile--state"
    @retry="load"
  >
    <UiCard testid-prefix="agenda--profile--card">
      <form
        class="flex flex-col gap-4"
        data-testid="agenda--profile--form-misc"
        @submit.prevent="submit"
      >
        <UiField
          :label="t('bookings.agenda.profile.headline')"
          for="agenda-headline"
          :error="fieldErrors.headline ?? null"
          testid-prefix="agenda--profile--headline"
        >
          <UiInput
            id="agenda-headline"
            v-model="values.headline"
            :invalid="!!fieldErrors.headline"
            testid-prefix="agenda--profile--headline"
          />
        </UiField>
        <UiField
          :label="t('bookings.agenda.profile.bio')"
          for="agenda-bio"
          testid-prefix="agenda--profile--bio"
        >
          <UiTextarea
            id="agenda-bio"
            v-model="values.bio"
            :maxlength="2000"
            testid-prefix="agenda--profile--bio"
          />
        </UiField>

        <div class="flex flex-col gap-2">
          <label class="flex items-center gap-2 text-sm">
            <input
              v-model="values.acceptsBookings"
              type="checkbox"
              class="size-4 accent-accent"
              data-testid="agenda--profile--accepts-bookings-check"
            />
            {{ t("bookings.agenda.profile.acceptsBookings") }}
          </label>
          <label class="flex items-center gap-2 text-sm">
            <input
              v-model="values.acceptsCorrections"
              type="checkbox"
              class="size-4 accent-accent"
              data-testid="agenda--profile--accepts-corrections-check"
            />
            {{ t("bookings.agenda.profile.acceptsCorrections") }}
          </label>
        </div>

        <div class="grid gap-4 sm:grid-cols-2">
          <UiField
            :label="t('bookings.agenda.profile.price')"
            for="agenda-price"
            :hint="t('bookings.agenda.profile.priceHint')"
            :error="fieldErrors.priceEuros ?? null"
            testid-prefix="agenda--profile--price"
          >
            <UiInput
              id="agenda-price"
              v-model="values.priceEuros"
              :invalid="!!fieldErrors.priceEuros"
              testid-prefix="agenda--profile--price"
            />
          </UiField>
          <UiField
            :label="t('bookings.agenda.profile.minutes')"
            for="agenda-minutes"
            :error="fieldErrors.sessionMinutes ?? null"
            testid-prefix="agenda--profile--minutes"
          >
            <UiInput
              id="agenda-minutes"
              v-model="values.sessionMinutes"
              type="number"
              :invalid="!!fieldErrors.sessionMinutes"
              testid-prefix="agenda--profile--minutes"
            />
          </UiField>
        </div>

        <fieldset class="flex flex-col gap-2" data-testid="agenda--profile--topics-tags">
          <legend class="mb-1 text-sm font-medium text-text-secondary">
            {{ t("bookings.agenda.profile.topics") }}
          </legend>
          <div class="flex flex-wrap gap-x-4 gap-y-2">
            <label v-for="code in TOPIC_CODES" :key="code" class="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                class="size-4 accent-accent"
                :checked="values.topics.includes(code)"
                :data-testid="`agenda--profile--topic-${code}-check`"
                @change="toggleTopic(code)"
              />
              {{ t(`bookings.topics.${code}`) }}
            </label>
          </div>
        </fieldset>

        <p
          v-if="saveError"
          role="alert"
          data-testid="agenda--profile--error-txt"
          class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
        >
          {{ saveError }}
        </p>
        <p
          v-if="saved"
          role="status"
          data-testid="agenda--profile--saved-txt"
          class="text-sm text-success"
        >
          {{ t("bookings.agenda.profile.saved") }}
        </p>
        <UiButton type="submit" :loading="isSaving" testid-prefix="agenda--profile--save">{{
          t("generic.actions.save")
        }}</UiButton>
      </form>
    </UiCard>
  </FeatureAsyncState>
</template>
