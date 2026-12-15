<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import type { SlotDayView } from "../transformers/teachers.transformer";

const props = defineProps<{ day: SlotDayView }>();

const emit = defineEmits<{ select: [slot: { id: string; label: string }] }>();
</script>

<template>
  <div class="flex flex-col gap-2" :data-testid="`teacher--slots--day-${props.day.key}-misc`">
    <h3
      :data-testid="`teacher--slots--day-${props.day.key}-title-txt`"
      class="text-sm font-semibold capitalize text-text-secondary"
    >
      {{ props.day.label }}
    </h3>
    <div class="flex flex-wrap gap-2">
      <UiButton
        v-for="slot in props.day.slots"
        :key="slot.id"
        variant="secondary"
        size="sm"
        :testid-prefix="`teacher--slots--slot-${slot.id}`"
        @click="emit('select', { id: slot.id, label: `${props.day.label}, ${slot.timeLabel}` })"
      >
        {{ slot.timeLabel }}
      </UiButton>
    </div>
  </div>
</template>
