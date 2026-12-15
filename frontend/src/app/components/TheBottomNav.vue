<script setup lang="ts">
import { ref } from "vue";
import { RouterLink } from "vue-router";
import { useNavEntries } from "~/app/composables/useNavEntries";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiModal from "~/shared/components/overlay/UiModal.vue";

const { primaryEntries, secondaryEntries } = useNavEntries();
const isMoreOpen = ref(false);
</script>

<template>
  <nav
    :aria-label="$t('nav.mainNavigation')"
    class="fixed inset-x-0 bottom-0 z-40 flex border-t border-border-subtle bg-surface-card/95 pb-[env(safe-area-inset-bottom)] backdrop-blur lg:hidden"
    data-testid="layout--nav--bottom-misc"
  >
    <RouterLink
      v-for="entry in primaryEntries"
      :key="entry.id"
      :to="entry.to"
      :data-testid="`layout--nav--bottom-${entry.id}-btn`"
      class="flex flex-1 flex-col items-center gap-1 py-2.5 text-[0.7rem] font-medium text-text-muted"
      active-class="!text-accent"
      :exact-active-class="entry.to === '/' ? '!text-accent' : ''"
    >
      <UiIcon :name="entry.icon" />
      {{ $t(entry.labelKey) }}
    </RouterLink>
    <button
      type="button"
      data-testid="layout--nav--bottom-more-btn"
      class="flex flex-1 flex-col items-center gap-1 py-2.5 text-[0.7rem] font-medium text-text-muted"
      @click="isMoreOpen = true"
    >
      <UiIcon name="sparkles" />
      {{ $t("nav.more") }}
    </button>
  </nav>

  <UiModal
    v-if="isMoreOpen"
    :title="$t('nav.more')"
    testid-prefix="layout--nav--more"
    @close="isMoreOpen = false"
  >
    <ul class="flex flex-col gap-1">
      <li v-for="entry in secondaryEntries" :key="entry.id">
        <RouterLink
          :to="entry.to"
          :data-testid="`layout--nav--more-${entry.id}-btn`"
          class="flex items-center gap-3 rounded-control px-3 py-3 text-sm font-medium text-text-secondary hover:bg-surface-raised"
          @click="isMoreOpen = false"
        >
          <UiIcon :name="entry.icon" />
          {{ $t(entry.labelKey) }}
        </RouterLink>
      </li>
    </ul>
  </UiModal>
</template>
