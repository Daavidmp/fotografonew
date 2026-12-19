import { computed, ref, watch, type Ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { useUserDirectoryStore } from "~/shared/stores/userDirectory";
import type { SendMessagePayload } from "../services/chat.service";
import { useChatStore } from "../stores/chat.store";
import { toMessageView } from "../transformers/chat.transformer";

/**
 * One open thread: loads it, marks it read when opened and whenever a message from the other person arrives,
 * and sends. Reacts to the id changing (the same page serves every `/chat/:id`).
 */
export function useConversationThread(conversationId: Ref<string>) {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useChatStore();
  const authentication = useAuthenticationStore();
  const directory = useUserDirectoryStore();

  // The chat list is gone, so the thread loads the conversations itself: it needs them for the other person's name
  // and so that live messages of this conversation are applied.
  const {
    isLoading,
    error,
    execute: load,
  } = useAsyncState(async (id: string) => {
    if (!store.conversations.some((candidate) => candidate.id === id))
      await store.loadConversations();
    await store.loadMessages(id);
  });
  const { execute: markRead } = useAsyncState((id: string) => store.markRead(id));
  const { isLoading: isSending, execute: sendOnce } = useAsyncState(
    async (id: string, payload: SendMessagePayload) => {
      await store.send(id, payload);
      return true;
    },
  );

  const raw = computed(() => store.messages[conversationId.value] ?? []);
  const messages = computed(() =>
    raw.value.map((dto) =>
      toMessageView(dto, {
        meId: authentication.userInfo?.id ?? null,
        nameOf: (id) => directory.nameOf(id),
        i18n: { t, te, d },
      }),
    ),
  );
  const conversation = computed(() =>
    store.conversations.find((candidate) => candidate.id === conversationId.value),
  );
  const personName = computed(() => {
    const otherId = conversation.value?.participants.find(
      (id) => id !== authentication.userInfo?.id,
    );
    return (otherId && directory.nameOf(otherId)) || t("chat.unknownPerson");
  });

  // Reading is only tracked once the opening load is done: the opening already marks it read.
  const isOpened = ref(false);

  watch(
    conversationId,
    async (id) => {
      isOpened.value = false;
      store.open(id);
      await load(id);
      await markRead(id);
      isOpened.value = true;
    },
    { immediate: true },
  );

  const lastIncomingId = computed(() => {
    const last = raw.value.at(-1);
    return last && last.senderId !== authentication.userInfo?.id ? last.id : null;
  });
  watch(lastIncomingId, (id) => {
    if (id && isOpened.value) void markRead(conversationId.value);
  });

  /** `true` when it was sent (the composer clears itself only then). */
  async function send(payload: SendMessagePayload): Promise<boolean> {
    return (await sendOnce(conversationId.value, payload)) === true;
  }

  return {
    messages,
    personName,
    isLoading,
    error,
    isSending,
    load: () => load(conversationId.value),
    send,
  };
}
