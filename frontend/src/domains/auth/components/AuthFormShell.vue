<script setup lang="ts">
import logoIconUrl from "~/assets/logo-icon.png";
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
    <header class="flex items-center gap-4 sm:gap-5">
      <img
        :src="logoIconUrl"
        alt="Photography Now"
        class="size-20 shrink-0 drop-shadow-xl drop-shadow-accent/30 sm:size-24"
        :data-testid="`${testidPrefix}-logo-misc`"
      />
      <div class="flex min-w-0 flex-col gap-1.5">
        <h1 :data-testid="`${testidPrefix}-title-txt`" class="text-3xl font-bold tracking-tight">
          {{ title }}
        </h1>
        <p :data-testid="`${testidPrefix}-subtitle-txt`" class="text-text-secondary">
          {{ subtitle }}
        </p>
      </div>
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
