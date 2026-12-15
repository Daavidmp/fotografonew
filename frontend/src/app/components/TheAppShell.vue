<script setup lang="ts">
import TheBottomNav from "./TheBottomNav.vue";
import TheSidebar from "./TheSidebar.vue";
</script>

<template>
  <div class="flex min-h-dvh" data-testid="layout--app--shell-misc">
    <TheSidebar />
    <main class="min-w-0 flex-1 pb-24 lg:pb-0">
      <slot />
    </main>
    <TheBottomNav />
  </div>
</template>
