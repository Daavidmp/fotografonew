<script setup lang="ts">
import UiIcon from "~/shared/components/display/UiIcon.vue";
</script>

<template>
  <div
    class="flex min-h-dvh items-center justify-center px-4 py-10"
    data-testid="layout--auth--shell-misc"
  >
    <div class="flex w-full max-w-md flex-col gap-10">
      <div class="flex items-center gap-3">
        <span
          class="flex size-10 items-center justify-center rounded-control bg-accent text-on-accent"
          ><UiIcon name="camera"
        /></span>
        <span class="text-xl font-bold tracking-tight">Photography Now</span>
      </div>
      <slot />
    </div>
  </div>
</template>
