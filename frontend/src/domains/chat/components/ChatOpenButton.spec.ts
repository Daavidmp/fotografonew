import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import * as chatService from "../services/chat.service";
import ChatOpenButton from "./ChatOpenButton.vue";

const push = vi.fn(() => Promise.resolve());
vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRouter: () => ({ push }),
}));
vi.mock("../services/chat.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

const BUTTON = '[data-testid="chat--open-btn"]';

describe("ChatOpenButton", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(console, "error").mockImplementation(() => undefined);
  });

  it("should open the chat of a correction and go to it", async () => {
    vi.mocked(chatService.fetchConversationByCorrection).mockResolvedValue({ id: "c1" } as never);
    const wrapper = mount(ChatOpenButton, { props: { correctionId: "k1" } });

    await wrapper.find(BUTTON).trigger("click");
    await flushPromises();

    expect(chatService.fetchConversationByCorrection).toHaveBeenCalledWith("k1");
    expect(push).toHaveBeenCalledWith("/chat/c1");
  });

  it("should open a direct chat with a person and use the given label", async () => {
    vi.mocked(chatService.openDirectConversation).mockResolvedValue({ id: "c2" } as never);
    const wrapper = mount(ChatOpenButton, { props: { userId: "u2", label: "Escribir" } });

    expect(wrapper.find(BUTTON).text()).toBe("Escribir");
    await wrapper.find(BUTTON).trigger("click");
    await flushPromises();

    expect(chatService.openDirectConversation).toHaveBeenCalledWith("u2");
    expect(push).toHaveBeenCalledWith("/chat/c2");
  });

  it("should warn inline and stay put when a direct chat is forbidden", async () => {
    vi.mocked(chatService.openDirectConversation).mockRejectedValue({ response: { status: 403 } });
    const wrapper = mount(ChatOpenButton, {
      props: { userId: "u2", testidPrefix: "bookings--card--chat" },
    });

    await wrapper.find('[data-testid="bookings--card--chat-btn"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-testid="bookings--card--chat--forbidden-txt"]').text()).toContain(
      "equipo",
    );
    expect(push).not.toHaveBeenCalled();
  });
});
