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
    const wrapper = mount(ChatOpenButton, {
      props: { correctionId: "k1", label: "Hablar de la foto" },
    });

    expect(wrapper.find(BUTTON).text()).toBe("Hablar de la foto");

    await wrapper.find(BUTTON).trigger("click");
    await flushPromises();

    expect(chatService.fetchConversationByCorrection).toHaveBeenCalledWith("k1");
    expect(push).toHaveBeenCalledWith("/chat/c1");
  });
});
