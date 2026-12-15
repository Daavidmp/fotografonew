<script setup lang="ts">
import { ref } from "vue";
import { useLessonPlayer } from "../composables/useLessonPlayer";

/** The `<video>` of an unlocked lesson. Resumes and saves progress on its own; the page asks it to `seek`. */
const props = defineProps<{
  lessonId: string;
  videoUrl: string;
  poster: string | null;
  resumeSeconds: number;
}>();

const video = ref<HTMLVideoElement | null>(null);
const player = useLessonPlayer(
  video,
  () => props.lessonId,
  () => props.resumeSeconds,
);

defineExpose({ seek: player.seek });
</script>

<template>
  <video
    ref="video"
    :src="props.videoUrl"
    :poster="props.poster ?? undefined"
    controls
    preload="metadata"
    data-testid="lessons--player--video-misc"
    class="aspect-video w-full rounded-card bg-surface-page"
    @loadedmetadata="player.onLoadedMetadata"
    @play="player.onPlay"
    @pause="player.onPause"
    @ended="player.onPause"
  />
</template>
