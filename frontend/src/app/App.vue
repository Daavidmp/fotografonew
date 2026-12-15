<script setup lang="ts">
import { computed } from "vue";
import { RouterView, useRoute } from "vue-router";
import TheAppShell from "./components/TheAppShell.vue";
import TheAuthLayout from "./components/TheAuthLayout.vue";
import TheFeedbackToasts from "./components/TheFeedbackToasts.vue";

const route = useRoute();

// The route declares which shell paints it; a route without one gets none (e.g. while the first navigation resolves).
const shell = computed(() => {
  if (route.meta.layout === "app") return TheAppShell;
  if (route.meta.layout === "auth") return TheAuthLayout;
  return null;
});
</script>

<template>
  <component :is="shell ?? 'div'">
    <RouterView />
  </component>
  <TheFeedbackToasts />
</template>
