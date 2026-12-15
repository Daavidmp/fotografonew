<script setup lang="ts">
import { ref } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import type { BookingView } from "../transformers/bookings.transformer";

const props = defineProps<{ booking: BookingView }>();

const emit = defineEmits<{
  complete: [id: string];
  noShow: [id: string];
  saveUrl: [id: string, url: string];
}>();

const id = props.booking.id;
const url = ref(props.booking.meetingUrl ?? "");
</script>

<template>
  <UiCard :testid-prefix="`agenda--bookings--item-${id}`">
    <div class="flex flex-wrap items-start justify-between gap-2">
      <div class="flex min-w-0 flex-col gap-1">
        <p
          :data-testid="`agenda--bookings--student-${id}-txt`"
          class="truncate text-base font-semibold"
        >
          {{ props.booking.counterpartName }}
        </p>
        <p :data-testid="`agenda--bookings--when-${id}-txt`" class="text-sm text-text-secondary">
          <span class="capitalize">{{ props.booking.dayLabel }}</span> ·
          {{ props.booking.timeLabel }}
        </p>
        <p
          v-if="props.booking.note"
          :data-testid="`agenda--bookings--note-${id}-txt`"
          class="text-sm text-text-muted"
        >
          {{ props.booking.note }}
        </p>
      </div>
      <UiBadge :tone="props.booking.statusTone" :testid-prefix="`agenda--bookings--status-${id}`">{{
        props.booking.statusLabel
      }}</UiBadge>
    </div>

    <form
      v-if="props.booking.canEditUrl"
      class="mt-3 flex flex-col gap-2 sm:flex-row"
      :data-testid="`agenda--bookings--url-form-${id}-misc`"
      @submit.prevent="emit('saveUrl', id, url.trim())"
    >
      <div class="flex-1">
        <UiInput
          :id="`agenda-url-${id}`"
          v-model="url"
          type="url"
          :placeholder="$t('bookings.agenda.bookings.urlPlaceholder')"
          :testid-prefix="`agenda--bookings--url-${id}`"
        />
      </div>
      <UiButton
        type="submit"
        variant="secondary"
        :disabled="!url.trim()"
        :testid-prefix="`agenda--bookings--save-url-${id}`"
        >{{ $t("bookings.agenda.bookings.saveUrl") }}</UiButton
      >
    </form>

    <div
      v-if="props.booking.canResolve"
      class="mt-3 flex flex-col gap-2 sm:flex-row sm:justify-end"
    >
      <UiButton
        variant="danger"
        size="sm"
        :testid-prefix="`agenda--bookings--no-show-${id}`"
        @click="emit('noShow', id)"
        >{{ $t("bookings.agenda.bookings.noShow") }}</UiButton
      >
      <UiButton
        size="sm"
        :testid-prefix="`agenda--bookings--complete-${id}`"
        @click="emit('complete', id)"
        >{{ $t("bookings.agenda.bookings.complete") }}</UiButton
      >
    </div>
  </UiCard>
</template>
