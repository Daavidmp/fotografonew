<script setup lang="ts">
import UiIconButton from "~/shared/components/actions/UiIconButton.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import type { SlotRowView } from "../transformers/agenda.transformer";

const props = defineProps<{ row: SlotRowView }>();

const emit = defineEmits<{ remove: [id: string] }>();
</script>

<template>
  <li
    class="flex items-center justify-between gap-3 py-3"
    :data-testid="`agenda--slots--row-${props.row.id}-misc`"
  >
    <div class="flex min-w-0 flex-col">
      <span
        :data-testid="`agenda--slots--day-${props.row.id}-txt`"
        class="text-sm font-medium capitalize"
        >{{ props.row.dayLabel }}</span
      >
      <span
        :data-testid="`agenda--slots--time-${props.row.id}-txt`"
        class="text-sm text-text-secondary"
        >{{ props.row.timeLabel }}</span
      >
    </div>
    <div class="flex items-center gap-2">
      <UiBadge
        :tone="props.row.isBooked ? 'success' : 'neutral'"
        :testid-prefix="`agenda--slots--state-${props.row.id}`"
      >
        {{
          props.row.isBooked
            ? props.row.bookingLabel || $t("bookings.agenda.slots.booked")
            : $t("bookings.agenda.slots.free")
        }}
      </UiBadge>
      <UiIconButton
        v-if="props.row.canDelete"
        icon="trash"
        :label="$t('bookings.agenda.slots.delete')"
        :testid-prefix="`agenda--slots--delete-${props.row.id}`"
        @click="emit('remove', props.row.id)"
      />
    </div>
  </li>
</template>
