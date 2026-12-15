<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import { usePaymentCountdown } from "../composables/usePaymentCountdown";
import type { BookingView } from "../transformers/bookings.transformer";

const props = defineProps<{ booking: BookingView; highlighted?: boolean }>();

const emit = defineEmits<{ cancel: [booking: BookingView] }>();

const { label: countdown, isExpired } = usePaymentCountdown(() => props.booking.createdAt);
const id = props.booking.id;
</script>

<template>
  <div
    :class="props.highlighted ? 'rounded-card ring-2 ring-accent' : ''"
    :data-testid="`bookings--list--item-${id}-misc`"
  >
    <UiCard :testid-prefix="`bookings--list--card-${id}`">
      <div class="flex flex-wrap items-start justify-between gap-2">
        <div class="flex min-w-0 flex-col gap-1">
          <p
            :data-testid="`bookings--list--teacher-${id}-txt`"
            class="truncate text-base font-semibold"
          >
            {{ props.booking.counterpartName }}
          </p>
          <p
            :data-testid="`bookings--list--day-${id}-txt`"
            class="text-sm capitalize text-text-secondary"
          >
            {{ props.booking.dayLabel }}
          </p>
          <p
            :data-testid="`bookings--list--time-${id}-txt`"
            class="flex items-center gap-1 text-sm text-text-secondary"
          >
            <UiIcon name="clock" :size="14" />{{ props.booking.timeLabel }} ·
            {{ props.booking.priceLabel }}
          </p>
        </div>
        <UiBadge :tone="props.booking.statusTone" :testid-prefix="`bookings--list--status-${id}`">{{
          props.booking.statusLabel
        }}</UiBadge>
      </div>

      <p
        v-if="props.booking.note"
        :data-testid="`bookings--list--note-${id}-txt`"
        class="mt-3 text-sm text-text-muted"
      >
        {{ props.booking.note }}
      </p>

      <div
        v-if="props.booking.isPendingPayment"
        :data-testid="`bookings--list--pending-${id}-misc`"
        class="mt-3 flex flex-col gap-1 rounded-control bg-warning-soft px-3 py-2 text-sm text-warning"
      >
        <p :data-testid="`bookings--list--pending-notice-${id}-txt`">
          {{ $t("bookings.list.pendingNotice") }}
        </p>
        <p :data-testid="`bookings--list--countdown-${id}-txt`" class="font-semibold">
          {{
            isExpired
              ? $t("bookings.list.expired")
              : $t("bookings.list.countdown", { time: countdown })
          }}
        </p>
        <p :data-testid="`bookings--list--payment-unavailable-${id}-txt`">
          {{ $t("bookings.list.paymentUnavailable") }}
        </p>
      </div>

      <a
        v-if="props.booking.status === 'CONFIRMED' && props.booking.meetingUrl"
        :href="props.booking.meetingUrl"
        target="_blank"
        rel="noopener noreferrer"
        :data-testid="`bookings--list--meeting-${id}-btn`"
        class="mt-3 inline-flex items-center gap-2 text-sm font-medium text-accent hover:underline"
      >
        <UiIcon name="video" :size="16" />{{ $t("bookings.list.joinCall") }}
      </a>
      <p
        v-else-if="props.booking.status === 'CONFIRMED'"
        :data-testid="`bookings--list--no-link-${id}-txt`"
        class="mt-3 text-sm text-text-muted"
      >
        {{ $t("bookings.list.noLink") }}
      </p>

      <div v-if="props.booking.canCancel" class="mt-3 flex justify-end">
        <UiButton
          variant="danger"
          size="sm"
          :testid-prefix="`bookings--list--cancel-${id}`"
          @click="emit('cancel', props.booking)"
        >
          {{ $t("bookings.list.cancel") }}
        </UiButton>
      </div>
    </UiCard>
  </div>
</template>
