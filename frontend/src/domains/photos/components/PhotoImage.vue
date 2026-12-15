<script setup lang="ts">
import { onMounted, ref, watch } from "vue";
import { usePhotoUrlsStore } from "../stores/photoUrls.store";

/** A photo known only by its id: asks for its temporary link (cached) and paints it. */
const props = withDefaults(
  defineProps<{ photoId: string; alt?: string; testidPrefix?: string }>(),
  {
    alt: "",
    testidPrefix: "photo-image",
  },
);

const photoUrls = usePhotoUrlsStore();
const src = ref<string | null>(null);
const failed = ref(false);

async function load(): Promise<void> {
  failed.value = false;
  try {
    src.value = await photoUrls.ensureUrl(props.photoId);
  } catch {
    failed.value = true;
  }
}

onMounted(load);
watch(() => props.photoId, load);
</script>

<template>
  <img
    v-if="src"
    :src="src"
    :alt="alt"
    loading="lazy"
    :data-testid="`${props.testidPrefix}-misc`"
    class="size-full object-cover"
  />
  <div
    v-else
    :data-testid="`${props.testidPrefix}-placeholder-misc`"
    class="size-full bg-surface-overlay"
    :class="{ 'animate-pulse': !failed }"
  />
</template>
