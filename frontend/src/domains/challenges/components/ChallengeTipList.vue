<script setup lang="ts">
import type { TipView } from "../transformers/challenges.transformer";

/** The challenge's tips, in the order the backend sends them. */
defineProps<{ tips: TipView[] }>();
</script>

<template>
  <ol class="flex flex-col gap-3" data-testid="challenges--tips--list-misc">
    <li
      v-for="(tip, index) in tips"
      :key="index"
      :data-testid="`challenges--tips--item-${index}-misc`"
      class="rounded-card border border-border-subtle bg-surface-card p-4"
    >
      <p :data-testid="`challenges--tips--item-${index}-title-txt`" class="text-sm font-semibold">
        {{ index + 1 }}. {{ tip.title }}
      </p>
      <p
        :data-testid="`challenges--tips--item-${index}-body-txt`"
        class="mt-1 text-sm text-text-secondary"
      >
        {{ tip.body }}
      </p>
    </li>
  </ol>
</template>
