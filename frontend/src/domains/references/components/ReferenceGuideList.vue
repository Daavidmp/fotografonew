<script setup lang="ts">
import type { GuideGroupView } from "../transformers/references.transformer";

/** "How to recreate it", grouped by aspect (light, lens, exposure, colour, composition). */
defineProps<{ groups: GuideGroupView[] }>();
</script>

<template>
  <div class="grid gap-4 sm:grid-cols-2" data-testid="references--guides--list-misc">
    <section
      v-for="group in groups"
      :key="group.aspect"
      :data-testid="`references--guides--group-${group.aspect}-misc`"
      class="rounded-card border border-border-subtle bg-surface-card p-4"
    >
      <h3
        :data-testid="`references--guides--group-${group.aspect}-title-txt`"
        class="mb-2 text-sm font-semibold text-accent"
      >
        {{ group.label }}
      </h3>
      <ul class="flex flex-col gap-2">
        <li
          v-for="(body, index) in group.bodies"
          :key="index"
          :data-testid="`references--guides--group-${group.aspect}-item-${index}-txt`"
          class="text-sm text-text-secondary"
        >
          {{ body }}
        </li>
      </ul>
    </section>
  </div>
</template>
