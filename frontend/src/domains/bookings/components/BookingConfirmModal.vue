<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiTextarea from "~/shared/components/form/UiTextarea.vue";
import UiModal from "~/shared/components/overlay/UiModal.vue";

const NOTE_MAX = 500;

const note = defineModel<string>("note", { required: true });

defineProps<{ slotLabel: string; priceLabel: string; error: string | null; loading: boolean }>();

const emit = defineEmits<{ confirm: []; close: [] }>();
</script>

<template>
  <UiModal
    :title="$t('bookings.confirm.title')"
    testid-prefix="teacher--confirm"
    @close="emit('close')"
  >
    <div class="flex flex-col gap-4">
      <p data-testid="teacher--confirm--slot-txt" class="text-sm font-medium capitalize">
        {{ slotLabel }}
      </p>
      <p data-testid="teacher--confirm--price-txt" class="text-sm text-text-secondary">
        {{ $t("bookings.confirm.price", { price: priceLabel }) }}
      </p>
      <UiField
        :label="$t('bookings.confirm.note')"
        for="teacher-confirm-note"
        :hint="$t('bookings.confirm.noteHint', { max: NOTE_MAX })"
        testid-prefix="teacher--confirm--note"
      >
        <UiTextarea
          id="teacher-confirm-note"
          v-model="note"
          :maxlength="NOTE_MAX"
          :rows="3"
          testid-prefix="teacher--confirm--note"
        />
      </UiField>
      <p
        v-if="error"
        role="alert"
        data-testid="teacher--confirm--error-txt"
        class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
      >
        {{ error }}
      </p>
      <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <UiButton variant="ghost" testid-prefix="teacher--confirm--cancel" @click="emit('close')">{{
          $t("generic.actions.cancel")
        }}</UiButton>
        <UiButton
          :loading="loading"
          testid-prefix="teacher--confirm--submit"
          @click="emit('confirm')"
          >{{ $t("bookings.confirm.submit") }}</UiButton
        >
      </div>
    </div>
  </UiModal>
</template>
