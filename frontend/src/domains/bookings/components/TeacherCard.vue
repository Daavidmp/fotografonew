<script setup lang="ts">
import UiAvatar from "~/shared/components/display/UiAvatar.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import type { TeacherCardView } from "../transformers/teachers.transformer";

defineProps<{ teacher: TeacherCardView }>();
</script>

<template>
  <UiCard
    :to="{ name: 'teacher-profile', params: { id: teacher.id } }"
    :testid-prefix="`teachers--list--item-${teacher.id}`"
  >
    <div class="flex items-start gap-3">
      <UiAvatar
        :name="teacher.name"
        :src="teacher.avatarUrl"
        :size="48"
        :testid-prefix="`teachers--list--avatar-${teacher.id}`"
      />
      <div class="flex min-w-0 flex-1 flex-col gap-1">
        <p
          :data-testid="`teachers--list--name-${teacher.id}-txt`"
          class="truncate text-base font-semibold"
        >
          {{ teacher.name }}
        </p>
        <p
          :data-testid="`teachers--list--headline-${teacher.id}-txt`"
          class="line-clamp-2 text-sm text-text-secondary"
        >
          {{ teacher.headline }}
        </p>
      </div>
    </div>
    <div class="mt-3 flex flex-wrap items-center gap-2">
      <UiBadge tone="accent" :testid-prefix="`teachers--list--price-${teacher.id}`">{{
        teacher.priceLabel
      }}</UiBadge>
      <UiBadge :testid-prefix="`teachers--list--minutes-${teacher.id}`">{{
        teacher.minutesLabel
      }}</UiBadge>
      <UiBadge
        v-for="topic in teacher.topics"
        :key="topic"
        :testid-prefix="`teachers--list--topic-${teacher.id}-${topic}`"
        >{{ topic }}</UiBadge
      >
    </div>
    <p
      :data-testid="`teachers--list--next-slot-${teacher.id}-txt`"
      class="mt-3 text-xs text-text-muted"
    >
      {{ teacher.nextSlotLabel }}
    </p>
  </UiCard>
</template>
