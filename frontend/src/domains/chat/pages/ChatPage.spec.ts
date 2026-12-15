import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import * as chatService from "../services/chat.service";
import * as connection from "../services/chatConnection.service";
import type { ChatListener } from "../services/chatConnection.service";
import ChatPage from "./ChatPage.vue";

vi.mock("../services/chat.service");
vi.mock("../services/chatConnection.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/users.service", () => ({
  fetchPublicProfiles: vi.fn(async () => [
    { id: "ana", displayName: "Ana García", staff: true, active: true },
  ]),
}));

const conversation = (
  id: string,
  kind: "DIRECT" | "CORRECTION",
  unread: number,
  lastMessage: object | null,
) => ({
  id,
  kind,
  correctionId: null,
  participants: ["me", "ana"],
  createdAt: "2026-12-01T10:00:00Z",
  unread,
  lastMessage,
});
const last = {
  id: "m1",
  conversationId: "c1",
  senderId: "ana",
  kind: "IMAGE",
  body: null,
  photo: null,
  createdAt: "2026-01-01T10:00:00Z",
};

function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  useAuthenticationStore().userInfo = { id: "me" } as never;
  return mount(ChatPage, { global: { plugins: [pinia] } });
}

describe("ChatPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(chatService.fetchConversations).mockResolvedValue([
      conversation("c1", "CORRECTION", 3, last),
      conversation("c2", "DIRECT", 0, null),
    ] as never);
  });

  it("should list the chats with the other person, preview, kind and unread counter", async () => {
    const wrapper = mountPage();
    await flushPromises();

    expect(wrapper.find('[data-testid="chat--list--item-c1-name-txt"]').text()).toBe("Ana García");
    expect(wrapper.find('[data-testid="chat--list--item-c1-preview-txt"]').text()).toBe("📷 Foto");
    expect(wrapper.find('[data-testid="chat--list--item-c1-kind-txt"]').text()).toBe("Corrección");
    expect(wrapper.find('[data-testid="chat--list--item-c1-unread-txt"]').text()).toBe("3");
    expect(wrapper.find('[data-testid="chat--list--item-c2-unread-txt"]').exists()).toBe(false);
    expect(wrapper.find('[data-testid="chat--list--item-c2-preview-txt"]').text()).toBe(
      "Sin mensajes todavía",
    );
  });

  it("should bump the unread counter when a live message arrives", async () => {
    const wrapper = mountPage();
    await flushPromises();
    const listener = vi.mocked(connection.connectChat).mock.calls[0]![0] as ChatListener;

    listener.onEvent({
      type: "message.created",
      conversationId: "c2",
      message: {
        id: "m9",
        senderId: "ana",
        kind: "TEXT",
        body: "Hola",
        photo: null,
        createdAt: new Date().toISOString(),
      },
    });
    await flushPromises();

    expect(wrapper.find('[data-testid="chat--list--item-c2-unread-txt"]').text()).toBe("1");
    expect(wrapper.find('[data-testid="chat--list--item-c2-preview-txt"]').text()).toBe("Hola");
  });

  it("should reload the list when a message arrives for a chat it does not have", async () => {
    mountPage();
    await flushPromises();
    const listener = vi.mocked(connection.connectChat).mock.calls[0]![0] as ChatListener;

    listener.onEvent({
      type: "message.created",
      conversationId: "nuevo",
      message: { id: "m", senderId: "ana", kind: "TEXT", body: "x", photo: null, createdAt: "" },
    });
    await flushPromises();

    expect(chatService.fetchConversations).toHaveBeenCalledTimes(2);
  });

  it("should catch up when the connection reports a reconnection", async () => {
    mountPage();
    await flushPromises();
    const listener = vi.mocked(connection.connectChat).mock.calls[0]![0] as ChatListener;

    listener.onResync();
    await flushPromises();

    expect(chatService.fetchConversations).toHaveBeenCalledTimes(2);
  });
});
