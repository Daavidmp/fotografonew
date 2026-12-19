// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import * as chatService from "../services/chat.service";
import type { ConversationDto, MessageDto } from "../services/chat.service";
import type { ChatEvent } from "../services/chatConnection.service";
import { MESSAGES_PAGE_SIZE, useChatStore } from "./chat.store";

vi.mock("../services/chat.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/users.service", () => ({ fetchPublicProfiles: vi.fn(async () => []) }));

const message = (id: string, minute: number, overrides: Partial<MessageDto> = {}): MessageDto => ({
  id,
  conversationId: "c1",
  senderId: "ana",
  kind: "TEXT",
  body: id,
  photo: null,
  createdAt: `2026-12-15T10:${String(minute).padStart(2, "0")}:00Z`,
  ...overrides,
});
const conversation = (id: string, unread = 0): ConversationDto => ({
  id,
  kind: "CORRECTION",
  correctionId: "k1",
  participants: ["me", "ana"],
  createdAt: "2026-12-01T10:00:00Z",
  unread,
  lastMessage: null,
});
const event = (id: string, conversationId = "c1", senderId = "ana"): ChatEvent => ({
  type: "message.created",
  conversationId,
  message: { id, senderId, kind: "TEXT", body: id, photo: null, createdAt: "2026-12-15T10:30:00Z" },
});

describe("chat store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
    useAuthenticationStore().userInfo = { id: "me" } as never;
    vi.mocked(chatService.fetchConversations).mockResolvedValue([
      conversation("c1"),
      conversation("c2"),
    ]);
  });

  it("should load messages oldest first although the backend sends the newest first", async () => {
    vi.mocked(chatService.fetchMessages).mockResolvedValue([
      message("m3", 3),
      message("m2", 2),
      message("m1", 1),
    ]);
    const store = useChatStore();

    await store.loadMessages("c1");

    expect(store.messages["c1"]!.map((m) => m.id)).toEqual(["m1", "m2", "m3"]);
    expect(store.hasOlder["c1"]).toBe(false);
  });

  it("should page older messages with the id of the oldest one held", async () => {
    const full = Array.from({ length: MESSAGES_PAGE_SIZE }, (_, i) => message(`n${i}`, 59 - i));
    vi.mocked(chatService.fetchMessages)
      .mockResolvedValueOnce(full)
      .mockResolvedValueOnce([message("old", 1)]);
    const store = useChatStore();

    await store.loadMessages("c1");
    expect(store.hasOlder["c1"]).toBe(true);
    await store.loadOlder("c1");

    expect(chatService.fetchMessages).toHaveBeenLastCalledWith(
      "c1",
      store.messages["c1"]![1]!.id,
      MESSAGES_PAGE_SIZE,
    );
    expect(store.messages["c1"]![0]!.id).toBe("old");
    expect(store.hasOlder["c1"]).toBe(false);
  });

  it("should add a live message to the list, count it unread and move the chat first", async () => {
    const store = useChatStore();
    await store.loadConversations();

    expect(store.applyEvent(event("m1", "c2"))).toBe(true);

    expect(store.conversations.map((c) => c.id)).toEqual(["c2", "c1"]);
    expect(store.conversations[0]).toMatchObject({
      unread: 1,
      lastMessage: { id: "m1", conversationId: "c2" },
    });
  });

  it("should not count as unread the messages of the open thread or the ones I sent", async () => {
    const store = useChatStore();
    await store.loadConversations();
    store.open("c1");

    store.applyEvent(event("m1", "c1"));
    store.applyEvent(event("m2", "c2", "me"));

    expect(store.conversations.map((c) => c.unread)).toEqual([0, 0]);
  });

  it("should ignore a message it already has, so the echo of my own send is not repeated", async () => {
    vi.mocked(chatService.fetchMessages).mockResolvedValue([]);
    vi.mocked(chatService.sendMessage).mockResolvedValue(message("m9", 9, { senderId: "me" }));
    const store = useChatStore();
    await store.loadConversations();
    await store.loadMessages("c1");

    await store.send("c1", { body: "m9" });
    store.applyEvent(event("m9", "c1", "me"));
    store.applyEvent(event("m5"));
    store.applyEvent(event("m5"));

    expect(store.messages["c1"]!.map((m) => m.id)).toEqual(["m9", "m5"]);
    expect(store.conversations.find((c) => c.id === "c1")!.unread).toBe(1);
  });

  it("should ask for a reload when the event belongs to a chat it does not know", async () => {
    const store = useChatStore();
    await store.loadConversations();

    expect(store.applyEvent(event("m1", "new"))).toBe(false);
  });

  it("should zero the unread counter once the chat is marked read", async () => {
    vi.mocked(chatService.fetchConversations).mockResolvedValue([conversation("c1", 3)]);
    const store = useChatStore();
    await store.loadConversations();

    await store.markRead("c1");

    expect(chatService.markConversationRead).toHaveBeenCalledWith("c1");
    expect(store.conversations[0]!.unread).toBe(0);
  });

  it("should catch up on the list and the open thread without losing older pages", async () => {
    vi.mocked(chatService.fetchMessages)
      .mockResolvedValueOnce([message("m2", 2), message("m1", 1)])
      .mockResolvedValueOnce([message("m3", 3), message("m2", 2)]);
    const store = useChatStore();
    await store.loadMessages("c1");
    store.open("c1");

    await store.resync();

    expect(chatService.fetchConversations).toHaveBeenCalledOnce();
    expect(store.messages["c1"]!.map((m) => m.id)).toEqual(["m1", "m2", "m3"]);
  });
});
