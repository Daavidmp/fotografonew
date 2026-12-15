<script setup lang="ts">
import { RouterLink, type RouteLocationRaw } from "vue-router";

/** Title, form slot and the "other screen" link shared by login and register. */
defineProps<{
  title: string;
  subtitle: string;
  alternativeText: string;
  alternativeLabel: string;
  alternativeTo: RouteLocationRaw;
  testidPrefix: string;
}>();
</script>

<template>
  <div class="flex flex-col gap-8" :data-testid="`${testidPrefix}-misc`">
    <header class="flex flex-col gap-2">
      <h1 :data-testid="`${testidPrefix}-title-txt`" class="text-3xl font-bold tracking-tight">
        {{ title }}
      </h1>
      <p :data-testid="`${testidPrefix}-subtitle-txt`" class="text-text-secondary">
        {{ subtitle }}
      </p>
    </header>

    <slot />

    <p class="text-sm text-text-secondary">
      <span :data-testid="`${testidPrefix}-alternative-txt`">{{ alternativeText }}</span>
      {{ " " }}
      <RouterLink
        :to="alternativeTo"
        :data-testid="`${testidPrefix}-alternative-btn`"
        class="font-medium text-accent hover:underline"
      >
        {{ alternativeLabel }}
      </RouterLink>
    </p>
  </div>
</template>
