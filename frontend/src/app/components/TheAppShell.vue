<script setup lang="ts">
import { NotificationsBell } from "~/domains/notifications";
import TheBottomNav from "./TheBottomNav.vue";
import TheSidebar from "./TheSidebar.vue";
</script>

<template>
  <div class="flex min-h-dvh" data-testid="layout--app--shell-misc">
    <TheSidebar />
    <main class="min-w-0 flex-1 pb-24 lg:pb-0">
      <header
        class="sticky top-0 z-30 flex items-center justify-end border-b border-border-subtle bg-surface-card/95 px-4 py-2 backdrop-blur"
        data-testid="layout--app--topbar-misc"
      >
        <NotificationsBell />
      </header>
      <slot />
    </main>
    <TheBottomNav />
  </div>
</template>
