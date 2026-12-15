<script setup lang="ts">
import type { MarkerView } from "../transformers/corrections.transformer";

/**
 * A photo (the default slot) with numbered points and an optional crop rectangle drawn over it, all in percentages.
 * When `interactive`, tapping the photo emits the point; the slot must fill the box so the percentages line up.
 */
const props = withDefaults(
  defineProps<{
    studentMarkers?: MarkerView[];
    correctorMarkers?: MarkerView[];
    crop?: { x: number; y: number; width: number; height: number } | null;
    interactive?: boolean;
    /** `width / height` of the photo when it is not known from the slot itself. */
    ratio?: number;
    testidPrefix?: string;
  }>(),
  {
    studentMarkers: () => [],
    correctorMarkers: () => [],
    crop: null,
    interactive: false,
    ratio: undefined,
    testidPrefix: "photo-marks",
  },
);

const emit = defineEmits<{ place: [point: { x: number; y: number }] }>();

function onTap(event: MouseEvent): void {
  const box = (event.currentTarget as HTMLElement).getBoundingClientRect();
  if (box.width === 0 || box.height === 0) return;
  emit("place", {
    x: ((event.clientX - box.left) / box.width) * 100,
    y: ((event.clientY - box.top) / box.height) * 100,
  });
}
</script>

<template>
  <div
    :data-testid="`${props.testidPrefix}-misc`"
    class="relative mx-auto w-full overflow-hidden rounded-card border border-border-subtle bg-surface-overlay"
    :style="props.ratio ? { aspectRatio: String(props.ratio) } : undefined"
  >
    <slot />
    <div
      v-if="props.crop"
      :data-testid="`${props.testidPrefix}-crop-misc`"
      class="pointer-events-none absolute border-2 border-dashed border-warning"
      :style="{
        left: `${props.crop.x}%`,
        top: `${props.crop.y}%`,
        width: `${props.crop.width}%`,
        height: `${props.crop.height}%`,
      }"
    />
    <button
      v-if="props.interactive"
      type="button"
      :aria-label="$t('corrections.photo.place')"
      :data-testid="`${props.testidPrefix}-surface-btn`"
      class="absolute inset-0 cursor-crosshair"
      @click="onTap"
    />
    <span
      v-for="marker in props.studentMarkers"
      :key="`student-${marker.label}`"
      :data-testid="`${props.testidPrefix}-student-${marker.label}-misc`"
      class="pointer-events-none absolute flex size-7 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full bg-accent text-xs font-bold text-on-accent ring-2 ring-surface-card"
      :style="{ left: `${marker.x}%`, top: `${marker.y}%` }"
    >
      {{ marker.label }}
    </span>
    <span
      v-for="marker in props.correctorMarkers"
      :key="`corrector-${marker.label}`"
      :data-testid="`${props.testidPrefix}-corrector-${marker.label}-misc`"
      class="pointer-events-none absolute flex size-7 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full bg-success text-xs font-bold text-surface-page ring-2 ring-surface-card"
      :style="{ left: `${marker.x}%`, top: `${marker.y}%` }"
    >
      {{ marker.label }}
    </span>
  </div>
</template>
