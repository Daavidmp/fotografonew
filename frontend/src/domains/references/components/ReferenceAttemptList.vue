<script setup lang="ts">
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { AttemptView } from "../transformers/references.transformer";

/** My earlier attempts at this reference (photo through the backend's temporary link, plus the date). */
defineProps<{ attempts: AttemptView[] }>();
</script>

<template>
  <ul class="grid grid-cols-2 gap-3 sm:grid-cols-3" data-testid="references--attempts--list-misc">
    <li
      v-for="attempt in attempts"
      :key="attempt.id"
      :data-testid="`references--attempts--item-${attempt.id}-misc`"
      class="overflow-hidden rounded-card border border-border-subtle bg-surface-card"
    >
      <div class="aspect-[4/3] bg-surface-overlay">
        <img
          v-if="attempt.photoUrl"
          :src="attempt.photoUrl"
          alt=""
          loading="lazy"
          :data-testid="`references--attempts--item-${attempt.id}-photo-misc`"
          class="size-full object-cover"
        />
        <span v-else class="flex size-full items-center justify-center text-text-muted"
          ><UiIcon name="image" :size="28"
        /></span>
      </div>
      <p
        :data-testid="`references--attempts--item-${attempt.id}-date-txt`"
        class="px-3 py-2 text-xs text-text-muted"
      >
        {{ attempt.createdLabel }}
      </p>
    </li>
  </ul>
</template>
