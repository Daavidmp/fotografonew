<script setup lang="ts">
import { RouterLink, type RouteLocationRaw } from "vue-router";
import UiIcon from "../display/UiIcon.vue";

/** The frame of one page: optional back link, title, subtitle, an actions slot and the content. */
withDefaults(
  defineProps<{
    title: string;
    subtitle?: string;
    /** Where the back arrow goes; omitted on top-level pages. */
    backTo?: RouteLocationRaw;
    testidPrefix?: string;
  }>(),
  { subtitle: undefined, backTo: undefined, testidPrefix: "page" },
);
</script>

<template>
  <section
    class="mx-auto flex w-full max-w-5xl flex-col gap-6 px-4 py-6 sm:px-6 lg:py-8"
    :data-testid="`${testidPrefix}-misc`"
  >
    <header class="flex flex-wrap items-start justify-between gap-4">
      <div class="flex min-w-0 flex-col gap-1">
        <RouterLink
          v-if="backTo"
          :to="backTo"
          :data-testid="`${testidPrefix}-back-btn`"
          class="mb-1 inline-flex items-center gap-1 text-sm text-text-muted hover:text-text-primary"
        >
          <UiIcon name="arrow-left" :size="16" />
          {{ $t("generic.actions.back") }}
        </RouterLink>
        <h1
          :data-testid="`${testidPrefix}-title-txt`"
          class="truncate text-2xl font-bold tracking-tight"
        >
          {{ title }}
        </h1>
        <p
          v-if="subtitle"
          :data-testid="`${testidPrefix}-subtitle-txt`"
          class="text-sm text-text-secondary"
        >
          {{ subtitle }}
        </p>
      </div>
      <div v-if="$slots.actions" class="flex items-center gap-2"><slot name="actions" /></div>
    </header>
    <slot />
  </section>
</template>
