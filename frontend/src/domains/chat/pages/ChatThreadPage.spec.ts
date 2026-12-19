import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import * as chatService from "../services/chat.service";
import * as connection from "../services/chatConnection.service";
import ChatThreadPage from "./ChatThreadPage.vue";

vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRoute: () => ({ params: { id: "c1" } }),
}));
vi.mock("../services/chat.service");
vi.mock("../services/chatConnection.service");
vi.mock("emoji-picker-element", () => ({}));
vi.mock("~/domains/photos", () => ({ PhotoPicker: { template: "<div />" } }));
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/users.service", () => ({
  fetchPublicProfiles: vi.fn(async (ids: string[]) =>
    ids.map((id) => ({ id, displayName: id === "ana" ? "Ana" : "Yo", staff: false, active: true })),
  ),
}));

const conversation = {
  id: "c1",
  kind: "CORRECTION" as const,
  correctionId: "k1",
  participants: ["me", "ana"],
  createdAt: "2026-12-01T10:00:00Z",
  unread: 1,
  lastMessage: null,
};
const msg = (id: string, minute: number, senderId = "ana", extra = {}) => ({
  id,
  conversationId: "c1",
  senderId,
  kind: "TEXT" as const,
  body: `texto ${id}`,
  photo: null,
  createdAt: `2026-12-15T10:0${minute}:00Z`,
  ...extra,
});

function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  useAuthenticationStore().userInfo = { id: "me" } as never;
  return mount(ChatThreadPage, { global: { plugins: [pinia] } });
}

describe("ChatThreadPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(chatService.fetchConversations).mockResolvedValue([conversation]);
  });

  it("should show the thread oldest first, mark it read and connect the live socket", async () => {
    vi.mocked(chatService.fetchMessages).mockResolvedValue([
      msg("m2", 2, "me", {
        kind: "IMAGE",
        body: "pie",
        photo: { id: "p", url: "https://img/p", expiresAt: "" },
      }),
      msg("m1", 1),
    ]);

    const wrapper = mountPage();
    await flushPromises();

    const bubbles = wrapper.findAll(
      '[data-testid^="chat--bubble--"][data-testid$="-misc"]:not([data-testid$="-photo-misc"])',
    );
    expect(bubbles.map((bubble) => bubble.attributes("data-testid"))).toEqual([
      "chat--bubble--m1-misc",
      "chat--bubble--m2-misc",
    ]);
    expect(wrapper.find('[data-testid="chat--bubble--m2-photo-misc"]').attributes("src")).toBe(
      "https://img/p",
    );
    expect(wrapper.find('[data-testid="chat--bubble--m2-text-txt"]').text()).toBe("pie");
    expect(wrapper.find('[data-testid="chat--thread--name-txt"]').text()).toBe("Ana");
    expect(chatService.markConversationRead).toHaveBeenCalledWith("c1");
    expect(connection.connectChat).toHaveBeenCalledOnce();
  });

  it("should flag a photo that was deleted", async () => {
    vi.mocked(chatService.fetchMessages).mockResolvedValue([
      msg("m1", 1, "ana", { kind: "IMAGE", body: null }),
    ]);

    const wrapper = mountPage();
    await flushPromises();

    expect(wrapper.find('[data-testid="chat--bubble--m1-removed-txt"]').text()).toBe(
      "Foto eliminada",
    );
  });

  it("should load earlier messages from the oldest one shown", async () => {
    const page = Array.from({ length: 30 }, (_, i) => msg(`n${i}`, 9 - Math.floor(i / 4)));
    vi.mocked(chatService.fetchMessages)
      .mockResolvedValueOnce(page)
      .mockResolvedValueOnce([msg("old", 0)]);
    const wrapper = mountPage();
    await flushPromises();

    await wrapper.find('[data-testid="chat--thread--older-btn"]').trigger("click");
    await flushPromises();

    expect(chatService.fetchMessages).toHaveBeenLastCalledWith("c1", expect.any(String), 30);
    expect(wrapper.find('[data-testid="chat--bubble--old-misc"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="chat--thread--older-btn"]').exists()).toBe(false);
  });

  it("should leave the connection when the page goes away", async () => {
    vi.mocked(chatService.fetchMessages).mockResolvedValue([]);
    const wrapper = mountPage();
    await flushPromises();

    wrapper.unmount();

    expect(connection.disconnectChat).toHaveBeenCalledOnce();
  });
});
