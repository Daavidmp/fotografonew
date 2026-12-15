<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from "vue";
import hero1 from "~/assets/auth-hero.jpg";
import hero2 from "~/assets/auth-hero-2.jpg";
import hero3 from "~/assets/auth-hero-3.jpg";
import hero4 from "~/assets/auth-hero-4.jpg";

const HEROES = [hero1, hero2, hero3, hero4];
const SLIDE_MS = 5000;

const current = ref(0);
let timer: ReturnType<typeof setInterval> | undefined;

onMounted(() => {
  // Someone who asked the system for less motion keeps the first photo still.
  if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) return;
  timer = setInterval(() => (current.value = (current.value + 1) % HEROES.length), SLIDE_MS);
});
onBeforeUnmount(() => clearInterval(timer));
</script>

<template>
  <div class="flex min-h-dvh" data-testid="layout--auth--shell-misc">
    <!-- Desktop only: the photo takes half the screen; on a phone the form needs all the room. -->
    <aside
      class="relative hidden w-1/2 overflow-hidden lg:block"
      data-testid="layout--auth--hero-misc"
    >
      <!-- All photos stay stacked and only the opacity changes, so the swap is a crossfade with no reload. -->
      <img
        v-for="(url, index) in HEROES"
        :key="url"
        :src="url"
        alt=""
        class="absolute inset-0 size-full object-cover transition-[opacity,scale] duration-[1500ms] ease-out"
        :class="index === current ? 'scale-100 opacity-100' : 'scale-105 opacity-0'"
        :data-testid="`layout--auth--hero-${index}-misc`"
      />
      <div
        class="absolute inset-0 bg-gradient-to-t from-surface-page via-surface-page/40 to-surface-page/10"
      />
      <div class="absolute inset-x-0 bottom-0 flex flex-col gap-3 p-12">
        <p class="max-w-md text-3xl font-bold tracking-tight" data-testid="layout--auth--claim-txt">
          {{ $t("auth.hero.claim") }}
        </p>
        <p class="max-w-md text-text-secondary" data-testid="layout--auth--subclaim-txt">
          {{ $t("auth.hero.subclaim") }}
        </p>
        <div class="mt-2 flex gap-1.5" aria-hidden="true">
          <span
            v-for="(url, index) in HEROES"
            :key="url"
            class="h-1 rounded-full transition-all duration-500"
            :class="index === current ? 'w-8 bg-text-primary' : 'w-3 bg-text-primary/30'"
          />
        </div>
      </div>
    </aside>

    <div class="flex flex-1 items-center justify-center px-4 py-10">
      <div class="flex w-full max-w-md flex-col gap-8">
        <slot />
      </div>
    </div>
  </div>
</template>
