<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import UiTextarea from "~/shared/components/form/UiTextarea.vue";
import {
  MAX_DETAIL_LENGTH,
  MAX_SUGGESTIONS,
  type DeliveryErrors,
  type DraftCrop,
  type DraftSuggestion,
} from "../transformers/corrections.transformer";

/**
 * The corrector's delivery form: 1 to 10 suggestions (each with an optional point on the photo, placed by tapping
 * the photo) and an optional crop. The page owns the state and the submit; this only edits it.
 */
const props = withDefaults(
  defineProps<{ errors: DeliveryErrors; isLoading: boolean; testidPrefix?: string }>(),
  {
    testidPrefix: "correction-deliver",
  },
);

const suggestions = defineModel<DraftSuggestion[]>("suggestions", { required: true });
const crop = defineModel<DraftCrop>("crop", { required: true });
const placingIndex = defineModel<number | null>("placingIndex", { required: true });

defineEmits<{ add: []; remove: [index: number]; clearLocation: [index: number]; submit: [] }>();
</script>

<template>
  <form
    class="flex flex-col gap-4"
    novalidate
    :data-testid="`${props.testidPrefix}-misc`"
    @submit.prevent="$emit('submit')"
  >
    <h2 :data-testid="`${props.testidPrefix}-title-txt`" class="text-lg font-semibold">
      {{ $t("corrections.deliver.title") }}
    </h2>
    <p :data-testid="`${props.testidPrefix}-hint-txt`" class="text-sm text-text-secondary">
      {{ $t("corrections.deliver.hint") }}
    </p>

    <UiCard
      v-for="(suggestion, index) in suggestions"
      :key="index"
      :testid-prefix="`${props.testidPrefix}-item-${index}`"
    >
      <div class="flex flex-col gap-3">
        <div class="flex items-center justify-between gap-2">
          <span
            :data-testid="`${props.testidPrefix}-item-${index}-number-txt`"
            class="text-sm font-semibold text-success"
          >
            {{ $t("corrections.deliver.number", { n: index + 1 }) }}
          </span>
          <button
            v-if="suggestions.length > 1"
            type="button"
            :data-testid="`${props.testidPrefix}-item-${index}-remove-btn`"
            class="text-text-muted hover:text-danger"
            :aria-label="$t('generic.actions.delete')"
            @click="$emit('remove', index)"
          >
            <UiIcon name="trash" :size="18" />
          </button>
        </div>
        <UiField
          :for="`${props.testidPrefix}-title-${index}`"
          :label="$t('corrections.deliver.titleLabel')"
          :error="errors.titles?.[index]"
          :testid-prefix="`${props.testidPrefix}-item-${index}-title`"
        >
          <UiInput
            :id="`${props.testidPrefix}-title-${index}`"
            v-model="suggestion.title"
            :invalid="Boolean(errors.titles?.[index])"
            :testid-prefix="`${props.testidPrefix}-item-${index}-title`"
          />
        </UiField>
        <UiField
          :for="`${props.testidPrefix}-detail-${index}`"
          :label="$t('corrections.deliver.detailLabel')"
          :testid-prefix="`${props.testidPrefix}-item-${index}-detail`"
        >
          <UiTextarea
            :id="`${props.testidPrefix}-detail-${index}`"
            v-model="suggestion.detail"
            :rows="2"
            :maxlength="MAX_DETAIL_LENGTH"
            :testid-prefix="`${props.testidPrefix}-item-${index}-detail`"
          />
        </UiField>
        <div class="flex flex-wrap items-center gap-2">
          <UiButton
            size="sm"
            :variant="placingIndex === index ? 'primary' : 'secondary'"
            :testid-prefix="`${props.testidPrefix}-item-${index}-place`"
            @click="placingIndex = placingIndex === index ? null : index"
          >
            <UiIcon name="target" :size="16" />
            {{
              placingIndex === index
                ? $t("corrections.deliver.placing")
                : $t("corrections.deliver.place")
            }}
          </UiButton>
          <template v-if="suggestion.x !== null && suggestion.y !== null">
            <span
              :data-testid="`${props.testidPrefix}-item-${index}-location-txt`"
              class="text-xs text-text-muted"
            >
              {{ $t("corrections.deliver.location", { x: suggestion.x, y: suggestion.y }) }}
            </span>
            <UiButton
              size="sm"
              variant="ghost"
              :testid-prefix="`${props.testidPrefix}-item-${index}-clear`"
              @click="$emit('clearLocation', index)"
            >
              {{ $t("corrections.deliver.clearLocation") }}
            </UiButton>
          </template>
        </div>
      </div>
    </UiCard>

    <p
      v-if="errors.suggestions"
      role="alert"
      :data-testid="`${props.testidPrefix}-count-error-txt`"
      class="text-sm text-danger"
    >
      {{ errors.suggestions }}
    </p>
    <UiButton
      v-if="suggestions.length < MAX_SUGGESTIONS"
      variant="secondary"
      :testid-prefix="`${props.testidPrefix}-add`"
      @click="$emit('add')"
    >
      <UiIcon name="plus" :size="18" />
      {{ $t("corrections.deliver.add") }}
    </UiButton>

    <UiCard :testid-prefix="`${props.testidPrefix}-crop`">
      <label class="flex items-center gap-3 text-sm font-medium">
        <input
          v-model="crop.enabled"
          type="checkbox"
          :data-testid="`${props.testidPrefix}-crop-enabled-check`"
          class="size-4 accent-accent"
        />
        {{ $t("corrections.deliver.cropToggle") }}
      </label>
      <div v-if="crop.enabled" class="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
        <UiField
          v-for="field in ['x', 'y', 'width', 'height'] as const"
          :key="field"
          :for="`${props.testidPrefix}-crop-${field}`"
          :label="$t(`corrections.deliver.crop.${field}`)"
          :testid-prefix="`${props.testidPrefix}-crop-${field}`"
        >
          <UiInput
            :id="`${props.testidPrefix}-crop-${field}`"
            v-model="crop[field]"
            type="number"
            :testid-prefix="`${props.testidPrefix}-crop-${field}`"
          />
        </UiField>
        <p
          v-if="errors.crop"
          role="alert"
          :data-testid="`${props.testidPrefix}-crop-error-txt`"
          class="col-span-full text-sm text-danger"
        >
          {{ errors.crop }}
        </p>
      </div>
    </UiCard>

    <UiButton
      type="submit"
      size="lg"
      block
      :loading="isLoading"
      :testid-prefix="`${props.testidPrefix}-submit`"
    >
      {{ $t("corrections.deliver.submit") }}
    </UiButton>
  </form>
</template>
