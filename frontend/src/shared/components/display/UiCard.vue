<script setup lang="ts">
import { RouterLink, type RouteLocationRaw } from "vue-router";

withDefaults(
  defineProps<{
    /** Makes the whole card a link. */
    to?: RouteLocationRaw;
    padded?: boolean;
    testidPrefix?: string;
  }>(),
  { to: undefined, padded: true, testidPrefix: "card" },
);
</script>

<template>
  <RouterLink
    v-if="to"
    :to="to"
    :data-testid="`${testidPrefix}-misc`"
    class="block rounded-card border border-border-subtle bg-surface-card transition-colors hover:border-border-strong"
    :class="{ 'p-4 sm:p-5': padded }"
  >
    <slot />
  </RouterLink>
  <div
    v-else
    :data-testid="`${testidPrefix}-misc`"
    class="rounded-card border border-border-subtle bg-surface-card"
    :class="{ 'p-4 sm:p-5': padded }"
  >
    <slot />
  </div>
</template>
