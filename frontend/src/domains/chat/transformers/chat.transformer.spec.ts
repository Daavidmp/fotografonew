// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { ConversationDto, MessageDto } from "../services/chat.service";
import {
  composerState,
  countChars,
  MAX_MESSAGE_CHARS,
  mergeMessages,
  toConversationView,
  toMessageView,
} from "./chat.transformer";

const i18n: I18nLike = {
  t: (key) => key,
  te: () => true,
  d: (value, format) => `${format}:${new Date(value).toISOString()}`,
};
const NOW = new Date("2026-12-15T12:00:00Z");
const context = {
  meId: "me",
  nameOf: (id: string) => (id === "ana" ? "Ana" : ""),
  avatarOf: (id: string) => (id === "ana" ? "https://img.test/ana.jpg" : null),
  i18n,
  now: NOW,
};

const message = (overrides: Partial<MessageDto> = {}): MessageDto => ({
  id: "m1",
  conversationId: "c1",
  senderId: "ana",
  kind: "TEXT",
  body: "Hola",
  photo: null,
  createdAt: "2026-12-15T10:00:00Z",
  ...overrides,
});
const conversation = (overrides: Partial<ConversationDto> = {}): ConversationDto => ({
  id: "c1",
  kind: "DIRECT",
  correctionId: null,
  participants: ["me", "ana"],
  createdAt: "2026-12-01T10:00:00Z",
  unread: 2,
  lastMessage: message(),
  ...overrides,
});

describe("chat.transformer", () => {
  it("should count an emoji as one character, as the backend does", () => {
    expect(countChars("😀")).toBe(1);
    expect(countChars("a😀🇪🇸")).toBe(4);
    expect("😀".length).toBe(2);
  });

  it("should allow exactly 2000 characters and refuse 2001", () => {
    expect(composerState("😀".repeat(MAX_MESSAGE_CHARS)).canSend).toBe(true);
    expect(composerState("a".repeat(MAX_MESSAGE_CHARS + 1))).toMatchObject({
      tooLong: true,
      canSend: false,
    });
  });

  it("should not allow sending an empty or blank message", () => {
    expect(composerState("").canSend).toBe(false);
    expect(composerState("  \n ").canSend).toBe(false);
  });

  it("should name the other person, show their photo, preview the last text and show the time for today's messages", () => {
    expect(toConversationView(conversation(), context)).toEqual({
      id: "c1",
      name: "Ana",
      avatarUrl: "https://img.test/ana.jpg",
      kind: "DIRECT",
      kindLabel: "chat.kind.DIRECT",
      preview: "Hola",
      time: "time:2026-12-15T10:00:00.000Z",
      unread: 2,
      hasUnread: true,
    });
  });

  it("should preview a photo as '📷 Foto' and use the date for an older message", () => {
    const view = toConversationView(
      conversation({
        unread: null,
        lastMessage: message({ kind: "IMAGE", body: null, createdAt: "2026-12-10T10:00:00Z" }),
      }),
      context,
    );

    expect(view.preview).toBe("chat.photo");
    expect(view.time).toBe("short:2026-12-10T10:00:00.000Z");
    expect(view.hasUnread).toBe(false);
  });

  it("should keep the caption in the preview of a photo and fall back when the person is unknown", () => {
    const view = toConversationView(
      conversation({
        participants: ["me", "zoe"],
        lastMessage: message({ kind: "IMAGE", body: "mira" }),
      }),
      context,
    );

    expect(view.preview).toBe("📷 mira");
    expect(view.name).toBe("chat.unknownPerson");
  });

  it("should say there is nothing yet for a conversation without messages", () => {
    const view = toConversationView(conversation({ lastMessage: null }), context);

    expect(view.preview).toBe("chat.noMessages");
    expect(view.time).toBe("");
  });

  it("should mark own messages and expose a photo link or flag the removed photo", () => {
    const photo = { id: "p1", url: "https://img/1", expiresAt: "2026-12-15T11:00:00Z" };

    expect(toMessageView(message({ senderId: "me" }), context).mine).toBe(true);
    expect(toMessageView(message({ kind: "IMAGE", photo }), context)).toMatchObject({
      photoUrl: "https://img/1",
      photoRemoved: false,
    });
    expect(toMessageView(message({ kind: "IMAGE", photo: null }), context)).toMatchObject({
      photoUrl: null,
      photoRemoved: true,
    });
  });

  it("should merge messages chronologically without repeating an id", () => {
    const merged = mergeMessages(
      [message({ id: "b", createdAt: "2026-12-15T10:02:00Z" })],
      [
        message({ id: "c", createdAt: "2026-12-15T10:03:00Z" }),
        message({ id: "a", createdAt: "2026-12-15T10:01:00Z" }),
        message({ id: "b", createdAt: "2026-12-15T10:02:00Z" }),
      ],
    );

    expect(merged.map((m) => m.id)).toEqual(["a", "b", "c"]);
  });
});
