<script setup lang="ts">
import type { ChapterView } from "../transformers/lessons.transformer";

/** Chapters of the lesson; choosing one asks the player to jump there. */
defineProps<{ chapters: ChapterView[]; disabled?: boolean }>();
defineEmits<{ seek: [seconds: number] }>();
</script>

<template>
  <ol class="flex flex-col gap-1" data-testid="lessons--chapters--list-misc">
    <li v-for="chapter in chapters" :key="chapter.position">
      <button
        type="button"
        :disabled="disabled"
        :data-testid="`lessons--chapters--item-${chapter.position}-btn`"
        class="flex w-full items-center gap-3 rounded-control px-3 py-2 text-left text-sm hover:bg-surface-raised disabled:cursor-not-allowed disabled:opacity-60"
        @click="$emit('seek', chapter.startSeconds)"
      >
        <span class="w-12 shrink-0 font-mono text-xs text-accent">{{ chapter.startLabel }}</span>
        <span>{{ chapter.title }}</span>
      </button>
    </li>
  </ol>
</template>
