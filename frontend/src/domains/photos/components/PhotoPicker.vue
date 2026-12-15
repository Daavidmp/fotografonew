<script setup lang="ts">
import { onBeforeUnmount, ref } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import { usePhotoUpload } from "../composables/usePhotoUpload";
import type { UploadedPhoto } from "../transformers/photos.transformer";

/**
 * Lets the person choose a JPEG/PNG, uploads it and emits the stored photo. Shows a local preview while and after
 * uploading. The owner decides what to do with the photo (attach it to a correction, send it in a chat...).
 */
const props = withDefaults(defineProps<{ label?: string; testidPrefix?: string }>(), {
  label: undefined,
  testidPrefix: "photo-picker",
});

const emit = defineEmits<{ uploaded: [photo: UploadedPhoto] }>();

const { upload, isLoading, errorMessage } = usePhotoUpload();

const input = ref<HTMLInputElement | null>(null);
const previewUrl = ref<string | null>(null);

function revokePreview(): void {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value);
}

async function onFileChosen(event: Event): Promise<void> {
  const file = (event.target as HTMLInputElement).files?.[0];
  if (!file) return;
  revokePreview();
  previewUrl.value = URL.createObjectURL(file);
  const photo = await upload(file);
  if (photo) emit("uploaded", photo);
  // Clearing the input lets the person choose the same file again after a failure.
  if (input.value) input.value.value = "";
}

onBeforeUnmount(revokePreview);
</script>

<template>
  <div class="flex flex-col gap-3" :data-testid="`${props.testidPrefix}-misc`">
    <input
      ref="input"
      type="file"
      accept="image/jpeg,image/png"
      class="hidden"
      :data-testid="`${props.testidPrefix}-file-input`"
      @change="onFileChosen"
    />
    <img
      v-if="previewUrl"
      :src="previewUrl"
      alt=""
      :data-testid="`${props.testidPrefix}-preview-misc`"
      class="max-h-72 w-full rounded-card border border-border-subtle object-contain"
    />
    <UiButton
      variant="secondary"
      :loading="isLoading"
      :testid-prefix="`${props.testidPrefix}-choose`"
      @click="input?.click()"
    >
      <UiIcon name="upload" :size="18" />
      {{ label ?? $t("photos.choose") }}
    </UiButton>
    <p
      v-if="errorMessage"
      role="alert"
      :data-testid="`${props.testidPrefix}-error-txt`"
      class="text-sm text-danger"
    >
      {{ errorMessage }}
    </p>
  </div>
</template>
