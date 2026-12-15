<script setup lang="ts">
import { computed, ref } from "vue";
import UiIconButton from "~/shared/components/actions/UiIconButton.vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiTextarea from "~/shared/components/form/UiTextarea.vue";
import { useEmojiInsert } from "../composables/useEmojiInsert";
import type { SendMessagePayload } from "../services/chat.service";
import { composerState, MAX_MESSAGE_CHARS } from "../transformers/chat.transformer";
import ChatAttachModal from "./ChatAttachModal.vue";
import ChatEmojiPicker from "./ChatEmojiPicker.vue";

/**
 * Text box with emoji picker and screenshot attachment. `send` resolves to whether the message went out: the text
 * (or the modal) is kept when it failed, so nothing typed is lost. No `maxlength`: it counts UTF-16 units, and an
 * emoji is one character for the backend.
 */
const props = withDefaults(
  defineProps<{
    send: (payload: SendMessagePayload) => Promise<boolean>;
    isSending?: boolean;
    testidPrefix?: string;
  }>(),
  { isSending: false, testidPrefix: "chat--composer" },
);

const text = ref("");
const showEmoji = ref(false);
const showAttach = ref(false);
const field = ref<InstanceType<typeof UiTextarea> | null>(null);

const state = computed(() => composerState(text.value));
const { insert } = useEmojiInsert(
  text,
  () => (field.value?.$el as HTMLTextAreaElement | undefined) ?? null,
);

async function submit(): Promise<void> {
  if (!state.value.canSend || props.isSending) return;
  if (await props.send({ body: text.value.trim() })) text.value = "";
}

function sendPhoto(photoId: string, caption: string): Promise<boolean> {
  return props.send({ photoId, ...(caption ? { body: caption } : {}) });
}

function onEnter(event: KeyboardEvent): void {
  // Shift+Enter keeps its line break; Enter that confirms an IME composition is not a send.
  if (event.shiftKey || event.isComposing) return;
  event.preventDefault();
  void submit();
}
</script>

<template>
  <div class="relative flex flex-col gap-2" :data-testid="`${props.testidPrefix}-misc`">
    <div
      v-if="showEmoji"
      class="absolute bottom-full left-0 z-10 mb-2 overflow-hidden rounded-card border border-border-subtle shadow-lg"
      role="dialog"
      :aria-label="$t('chat.composer.emojiPicker')"
      :data-testid="`${props.testidPrefix}--emoji-popover-misc`"
    >
      <ChatEmojiPicker :testid-prefix="`${props.testidPrefix}--emoji`" @pick="insert" />
    </div>

    <!-- Bottom-aligned: the field grows upwards while the buttons stay level with its last line. -->
    <div class="flex items-end gap-2">
      <div class="flex h-11 shrink-0 items-center gap-0.5">
        <UiIconButton
          icon="smile"
          :label="$t('chat.composer.emoji')"
          :active="showEmoji"
          :testid-prefix="`${props.testidPrefix}--emoji-toggle`"
          @click="showEmoji = !showEmoji"
        />
        <UiIconButton
          icon="paperclip"
          :label="$t('chat.composer.attach')"
          :testid-prefix="`${props.testidPrefix}--attach`"
          @click="showAttach = true"
        />
      </div>
      <div class="min-w-0 flex-1" @keydown.enter="onEnter">
        <UiTextarea
          id="chat-composer-text"
          ref="field"
          v-model="text"
          :rows="1"
          auto-grow
          :placeholder="$t('chat.composer.placeholder')"
          :invalid="state.tooLong"
          :testid-prefix="props.testidPrefix"
        />
      </div>
      <UiButton
        class="w-11 shrink-0 px-0"
        :disabled="!state.canSend"
        :loading="isSending"
        :testid-prefix="`${props.testidPrefix}--send`"
        @click="submit"
      >
        <UiIcon name="send" :size="18" />
        <span class="sr-only">{{ $t("chat.composer.send") }}</span>
      </UiButton>
    </div>

    <p
      v-if="state.count > MAX_MESSAGE_CHARS * 0.8"
      :data-testid="`${props.testidPrefix}--counter-txt`"
      class="text-right text-xs"
      :class="state.tooLong ? 'text-danger' : 'text-text-muted'"
    >
      {{
        state.tooLong
          ? $t("chat.composer.tooLong", { max: MAX_MESSAGE_CHARS })
          : $t("chat.composer.counter", { count: state.count, max: MAX_MESSAGE_CHARS })
      }}
    </p>

    <ChatAttachModal
      v-if="showAttach"
      :send="sendPhoto"
      :testid-prefix="`${props.testidPrefix}--attach-modal`"
      @close="showAttach = false"
    />
  </div>
</template>
