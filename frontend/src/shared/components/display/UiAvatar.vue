<script setup lang="ts">
import { computed, ref, watch } from "vue";

const props = withDefaults(
  defineProps<{
    name: string;
    /** Profile photo. Without one, or if it fails to load, the initials show instead. */
    src?: string | null;
    size?: number;
    testidPrefix?: string;
  }>(),
  { src: null, size: 40, testidPrefix: "avatar" },
);

const failed = ref(false);
watch(
  () => props.src,
  () => (failed.value = false),
);

const showPhoto = computed(() => !!props.src && !failed.value);

const initials = computed(() =>
  props.name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((word) => word[0]!.toUpperCase())
    .join(""),
);
</script>

<template>
  <span
    :data-testid="`${testidPrefix}-txt`"
    :aria-label="name"
    role="img"
    class="inline-flex shrink-0 select-none items-center justify-center overflow-hidden rounded-full bg-accent-soft font-semibold text-accent ring-2 ring-surface-raised"
    :style="{ width: `${size}px`, height: `${size}px`, fontSize: `${Math.round(size * 0.38)}px` }"
  >
    <img
      v-if="showPhoto"
      :src="src!"
      alt=""
      loading="lazy"
      class="size-full object-cover"
      :data-testid="`${testidPrefix}-img-misc`"
      @error="failed = true"
    />
    <template v-else>{{ initials }}</template>
  </span>
</template>
