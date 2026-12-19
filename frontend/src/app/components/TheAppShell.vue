<script setup lang="ts">
import { RouterLink } from "vue-router";
import logoMarkUrl from "~/assets/logo-mark.png";
import { NotificationsBell } from "~/domains/notifications";
import { PlanAdBanner } from "~/domains/plans";
import TheBottomNav from "./TheBottomNav.vue";
import TheSidebar from "./TheSidebar.vue";
</script>

<template>
  <div class="flex min-h-dvh" data-testid="layout--app--shell-misc">
    <TheSidebar />
    <main class="min-w-0 flex-1 pb-24 lg:pb-0">
      <header
        class="sticky top-0 z-30 flex items-center justify-between border-b border-border-subtle bg-surface-card/95 px-4 py-2 backdrop-blur lg:justify-end"
        data-testid="layout--app--topbar-misc"
      >
        <!-- On a phone the sidebar is hidden, so the brand lives here. -->
        <RouterLink
          to="/"
          class="flex items-center gap-2.5 text-lg font-bold tracking-tight lg:hidden"
          data-testid="layout--app--brand-btn"
        >
          <img :src="logoMarkUrl" alt="" class="size-12" />
          Photography Now
        </RouterLink>
        <NotificationsBell />
      </header>
      <PlanAdBanner />
      <slot />
    </main>
    <TheBottomNav />
  </div>
</template>
