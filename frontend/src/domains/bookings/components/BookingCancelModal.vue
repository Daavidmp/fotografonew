<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiModal from "~/shared/components/overlay/UiModal.vue";

defineProps<{ teacherName: string; whenLabel: string; error: string | null; loading: boolean }>();

const emit = defineEmits<{ confirm: []; close: [] }>();
</script>

<template>
  <UiModal
    :title="$t('bookings.cancel.title')"
    testid-prefix="bookings--cancel"
    @close="emit('close')"
  >
    <div class="flex flex-col gap-4">
      <p data-testid="bookings--cancel--question-txt" class="text-sm text-text-secondary">
        {{ $t("bookings.cancel.question", { teacher: teacherName, when: whenLabel }) }}
      </p>
      <p data-testid="bookings--cancel--policy-txt" class="text-xs text-text-muted">
        {{ $t("bookings.cancel.policy") }}
      </p>
      <p
        v-if="error"
        role="alert"
        data-testid="bookings--cancel--error-txt"
        class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
      >
        {{ error }}
      </p>
      <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <UiButton variant="ghost" testid-prefix="bookings--cancel--keep" @click="emit('close')">{{
          $t("bookings.cancel.keep")
        }}</UiButton>
        <UiButton
          variant="danger"
          :loading="loading"
          testid-prefix="bookings--cancel--confirm"
          @click="emit('confirm')"
          >{{ $t("bookings.cancel.confirm") }}</UiButton
        >
      </div>
    </div>
  </UiModal>
</template>
