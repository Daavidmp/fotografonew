// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { MessageDto } from "../services/chat.service";
import {
  composerState,
  countChars,
  MAX_MESSAGE_CHARS,
  mergeMessages,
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
