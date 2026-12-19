<script setup lang="ts">
import { RouterLink } from "vue-router";
import { useNavEntries } from "~/app/composables/useNavEntries";
import logoMarkUrl from "~/assets/logo-mark.png";
import UiIcon from "~/shared/components/display/UiIcon.vue";

const { entries } = useNavEntries();
</script>

<template>
  <aside
    class="sticky top-0 hidden h-dvh w-64 shrink-0 flex-col gap-8 border-r border-border-subtle bg-surface-card px-4 py-6 lg:flex"
    data-testid="layout--nav--sidebar-misc"
  >
    <RouterLink
      to="/"
      class="flex items-center gap-3 px-1 text-xl font-bold leading-tight tracking-tight"
      data-testid="layout--nav--brand-btn"
    >
      <img
        :src="logoMarkUrl"
        alt=""
        class="size-16 shrink-0 drop-shadow-lg drop-shadow-accent/40"
      />
      Photography Now
    </RouterLink>
    <nav :aria-label="$t('nav.mainNavigation')" class="flex flex-col gap-1">
      <RouterLink
        v-for="entry in entries"
        :key="entry.id"
        :to="entry.to"
        :data-testid="`layout--nav--${entry.id}-btn`"
        class="flex items-center gap-3 rounded-control px-3 py-2.5 text-sm font-medium text-text-secondary transition-colors hover:bg-surface-raised hover:text-text-primary"
        active-class="!bg-accent-soft !text-accent"
        :exact-active-class="entry.to === '/' ? '!bg-accent-soft !text-accent' : ''"
      >
        <UiIcon :name="entry.icon" />
        <span :data-testid="`layout--nav--${entry.id}-txt`">{{ $t(entry.labelKey) }}</span>
      </RouterLink>
    </nav>
  </aside>
</template>
