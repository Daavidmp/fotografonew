<script setup lang="ts">
import { computed, ref } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import UiModal from "~/shared/components/overlay/UiModal.vue";
import { PhotoPicker, type UploadedPhoto } from "~/domains/photos";
import { composerState } from "../transformers/chat.transformer";

/** Choose a screenshot and an optional caption. `send` resolves to whether it went out. */
const props = withDefaults(
  defineProps<{
    send: (photoId: string, caption: string) => Promise<boolean>;
    testidPrefix?: string;
  }>(),
  {
    testidPrefix: "chat--attach",
  },
);
const emit = defineEmits<{ close: [] }>();

const photo = ref<UploadedPhoto | null>(null);
const caption = ref("");
const isSending = ref(false);

// The caption has the same limit as a message; it may be empty.
const captionTooLong = computed(() => composerState(caption.value).tooLong);

async function submit(): Promise<void> {
  if (!photo.value) return;
  isSending.value = true;
  try {
    if (await props.send(photo.value.id, caption.value.trim())) emit("close");
  } finally {
    isSending.value = false;
  }
}
</script>

<template>
  <UiModal
    :title="$t('chat.attach.title')"
    :testid-prefix="props.testidPrefix"
    @close="emit('close')"
  >
    <div class="flex flex-col gap-4">
      <PhotoPicker :testid-prefix="`${props.testidPrefix}--picker`" @uploaded="photo = $event" />
      <UiField
        :label="$t('chat.attach.caption')"
        for="chat-attach-caption"
        :testid-prefix="`${props.testidPrefix}--caption`"
      >
        <UiInput
          id="chat-attach-caption"
          v-model="caption"
          :placeholder="$t('chat.attach.captionPlaceholder')"
          :invalid="captionTooLong"
          :testid-prefix="`${props.testidPrefix}--caption`"
        />
      </UiField>
      <UiButton
        :disabled="!photo || captionTooLong"
        :loading="isSending"
        :testid-prefix="`${props.testidPrefix}--send`"
        @click="submit"
      >
        {{ $t("chat.attach.send") }}
      </UiButton>
    </div>
  </UiModal>
</template>
