<script setup lang="ts">
withDefaults(defineProps<{ size?: number; testidPrefix?: string }>(), {
  size: 24,
  testidPrefix: "spinner",
});
</script>

<template>
  <span
    role="status"
    :aria-label="$t('generic.states.loading')"
    :data-testid="`${testidPrefix}-misc`"
    class="inline-block animate-spin rounded-full border-2 border-border-strong border-t-accent"
    :style="{ width: `${size}px`, height: `${size}px` }"
  />
</template>
