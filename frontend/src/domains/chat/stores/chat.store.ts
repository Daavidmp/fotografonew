import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { useUserDirectoryStore } from "~/shared/stores/userDirectory";
import * as chatService from "../services/chat.service";
import type { ConversationDto, MessageDto, SendMessagePayload } from "../services/chat.service";
import type { ChatEvent } from "../services/chatConnection.service";
import { mergeMessages } from "../transformers/chat.transformer";

export const MESSAGES_PAGE_SIZE = 30;

/** Conversations and the messages loaded of each, kept current by REST loads and by socket events. */
export const useChatStore = defineStore("chat", () => {
  // ── State ──
  const conversations = ref<ConversationDto[]>([]);
  /** Chronological (oldest first), by conversation id. */
  const messages = ref<Record<string, MessageDto[]>>({});
  /** Whether the backend may still hold older messages than the ones loaded. */
  const hasOlder = ref<Record<string, boolean>>({});
  /** The thread on screen: its incoming messages are read on arrival instead of counted as unread. */
  const openId = ref<string | null>(null);

  // ── Actions ──
  async function loadConversations(): Promise<void> {
    conversations.value = await chatService.fetchConversations();
    await useUserDirectoryStore().ensure(
      conversations.value.flatMap((conversation) => conversation.participants),
    );
  }

  async function loadMessages(id: string): Promise<void> {
    const page = await chatService.fetchMessages(id, undefined, MESSAGES_PAGE_SIZE);
    // First load decides the cursor; a catch-up reload keeps the older pages already held.
    if (!messages.value[id]) hasOlder.value[id] = page.length >= MESSAGES_PAGE_SIZE;
    messages.value[id] = mergeMessages(messages.value[id] ?? [], page);
  }

  async function loadOlder(id: string): Promise<void> {
    const oldest = messages.value[id]?.[0];
    if (!oldest) return;
    const page = await chatService.fetchMessages(id, oldest.id, MESSAGES_PAGE_SIZE);
    hasOlder.value[id] = page.length >= MESSAGES_PAGE_SIZE;
    messages.value[id] = mergeMessages(messages.value[id] ?? [], page);
  }

  async function send(id: string, payload: SendMessagePayload): Promise<void> {
    const message = await chatService.sendMessage(id, payload);
    remember(message);
  }

  async function markRead(id: string): Promise<void> {
    await chatService.markConversationRead(id);
    const conversation = conversations.value.find((candidate) => candidate.id === id);
    if (conversation) conversation.unread = 0;
  }

  function open(id: string | null): void {
    openId.value = id;
  }

  /** `false` when the conversation is not in the list yet (a new chat): the caller reloads the list. */
  function applyEvent(event: ChatEvent): boolean {
    if (!conversations.value.some((conversation) => conversation.id === event.conversationId))
      return false;
    remember({ ...event.message, conversationId: event.conversationId });
    return true;
  }

  /** Puts a message in its thread and in the list, once: a repeat of a known id changes nothing. */
  function remember(message: MessageDto): void {
    const held = messages.value[message.conversationId];
    const isNew = !held?.some((candidate) => candidate.id === message.id);
    if (held) messages.value[message.conversationId] = mergeMessages(held, [message]);

    const index = conversations.value.findIndex(
      (conversation) => conversation.id === message.conversationId,
    );
    if (index < 0) return;
    const [conversation] = conversations.value.splice(index, 1);
    const wasLast = conversation!.lastMessage?.id === message.id;
    conversation!.lastMessage = { ...message, photo: null };
    const isMine = message.senderId === useAuthenticationStore().userInfo?.id;
    if (isNew && !wasLast && !isMine && openId.value !== message.conversationId) {
      conversation!.unread = (conversation!.unread ?? 0) + 1;
    }
    conversations.value.unshift(conversation!);
  }

  /** Catch-up after a reconnection: the socket does not guarantee delivery. */
  async function resync(): Promise<void> {
    await loadConversations();
    if (openId.value) await loadMessages(openId.value);
  }

  function clear(): void {
    conversations.value = [];
    messages.value = {};
    hasOlder.value = {};
    openId.value = null;
  }

  useSessionReset(clear);

  return {
    conversations,
    messages,
    hasOlder,
    openId,
    loadConversations,
    loadMessages,
    loadOlder,
    send,
    markRead,
    open,
    applyEvent,
    resync,
  };
});
