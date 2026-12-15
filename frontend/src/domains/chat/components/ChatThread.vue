<script setup lang="ts">
import { nextTick, ref, toRef, watch } from "vue";
import UiButton from "~/shared/components/actions/UiButton.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useConversationThread } from "../composables/useConversationThread";
import { useOlderMessages } from "../composables/useOlderMessages";
import ChatComposer from "./ChatComposer.vue";
import ChatMessageBubble from "./ChatMessageBubble.vue";

const props = defineProps<{ conversationId: string }>();

const id = toRef(props, "conversationId");
const { messages, personName, isLoading, error, isSending, load, send } = useConversationThread(id);
const { hasOlder, isLoadingOlder, loadOlder } = useOlderMessages(id);

const scroller = ref<HTMLElement | null>(null);

/** Older messages are prepended: keep what the person was reading where it was instead of jumping to the top. */
async function showOlder(): Promise<void> {
  const el = scroller.value;
  const before = el?.scrollHeight ?? 0;
  await loadOlder();
  await nextTick();
  if (el) el.scrollTop = el.scrollHeight - before;
}

// New messages (and the first load) scroll to the bottom, unless older ones were just prepended at the top.
watch(
  () => messages.value.at(-1)?.id,
  async () => {
    await nextTick();
    if (scroller.value) scroller.value.scrollTop = scroller.value.scrollHeight;
  },
);
</script>

<template>
  <div class="flex h-[70dvh] min-h-0 flex-col gap-3" data-testid="chat--thread-misc">
    <h2 data-testid="chat--thread--name-txt" class="truncate text-base font-semibold">
      {{ personName }}
    </h2>
    <div
      ref="scroller"
      class="min-h-0 flex-1 overflow-y-auto rounded-card bg-surface-card p-3"
      data-testid="chat--thread-messages-misc"
    >
      <FeatureAsyncState
        :is-loading="isLoading && messages.length === 0"
        :has-error="error !== null"
        :is-empty="messages.length === 0"
        :empty-title="$t('chat.emptyThread')"
        testid-prefix="chat--thread"
        @retry="load"
      >
        <div class="mb-3 flex justify-center">
          <UiButton
            v-if="hasOlder"
            variant="ghost"
            size="sm"
            :loading="isLoadingOlder"
            testid-prefix="chat--thread--older"
            @click="showOlder"
          >
            {{ $t("chat.loadOlder") }}
          </UiButton>
        </div>
        <ul class="flex flex-col gap-2" data-testid="chat--thread-list-table">
          <ChatMessageBubble v-for="message in messages" :key="message.id" :message="message" />
        </ul>
      </FeatureAsyncState>
    </div>
    <ChatComposer :send="send" :is-sending="isSending" />
  </div>
</template>
