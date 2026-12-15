import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import ChatComposer from "./ChatComposer.vue";

// The web component needs a real browser; the wrapper only listens for its `emoji-click`.
vi.mock("emoji-picker-element", () => ({}));
vi.mock("~/domains/photos", () => ({
  PhotoPicker: { template: '<div data-testid="photo-picker-stub" />' },
}));

const TEXT = '[data-testid="chat--composer-input"]';
const SEND = '[data-testid="chat--composer--send-btn"]';

function mountComposer(send = vi.fn(async () => true)) {
  return { send, wrapper: mount(ChatComposer, { props: { send }, attachTo: document.body }) };
}

describe("ChatComposer", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    document.body.innerHTML = "";
  });

  it("should send the trimmed text and clear the box when it went out", async () => {
    const { wrapper, send } = mountComposer();

    await wrapper.find(TEXT).setValue("  Hola 😀 ");
    await wrapper.find(SEND).trigger("click");
    await flushPromises();

    expect(send).toHaveBeenCalledWith({ body: "Hola 😀" });
    expect((wrapper.find(TEXT).element as HTMLTextAreaElement).value).toBe("");
  });

  it("should keep what was typed when sending failed", async () => {
    const { wrapper } = mountComposer(vi.fn(async () => false));

    await wrapper.find(TEXT).setValue("Hola");
    await wrapper.find(SEND).trigger("click");
    await flushPromises();

    expect((wrapper.find(TEXT).element as HTMLTextAreaElement).value).toBe("Hola");
  });

  it("should send on Enter but not on Shift+Enter", async () => {
    const { wrapper, send } = mountComposer();
    await wrapper.find(TEXT).setValue("Hola");

    await wrapper.find(TEXT).trigger("keydown", { key: "Enter", shiftKey: true });
    expect(send).not.toHaveBeenCalled();
    await wrapper.find(TEXT).trigger("keydown", { key: "Enter" });

    expect(send).toHaveBeenCalledOnce();
  });

  it("should refuse a message over 2000 characters and say so", async () => {
    const { wrapper } = mountComposer();

    await wrapper.find(TEXT).setValue("a".repeat(2001));

    expect(wrapper.find(SEND).attributes("disabled")).toBeDefined();
    expect(wrapper.find('[data-testid="chat--composer--counter-txt"]').text()).toContain("2000");
  });

  it("should accept 2000 emojis, because an emoji is one character", async () => {
    const { wrapper } = mountComposer();

    await wrapper.find(TEXT).setValue("😀".repeat(2000));

    expect(wrapper.find(SEND).attributes("disabled")).toBeUndefined();
    expect(wrapper.find('[data-testid="chat--composer--counter-txt"]').text()).toBe("2000/2000");
  });

  it("should insert the picked emoji at the cursor", async () => {
    const { wrapper } = mountComposer();
    const field = wrapper.find(TEXT);
    await field.setValue("ab");
    (field.element as HTMLTextAreaElement).setSelectionRange(1, 1);

    await wrapper.find('[data-testid="chat--composer--emoji-toggle-btn"]').trigger("click");
    const picker = document.body.querySelector("emoji-picker")!;
    picker.dispatchEvent(new CustomEvent("emoji-click", { detail: { unicode: "😀" } }));
    await flushPromises();

    expect((field.element as HTMLTextAreaElement).value).toBe("a😀b");
    expect((field.element as HTMLTextAreaElement).selectionStart).toBe(3);
  });

  it("should open the attach modal without sending anything", async () => {
    const { wrapper, send } = mountComposer();

    await wrapper.find('[data-testid="chat--composer--attach-btn"]').trigger("click");

    expect(
      document.body.querySelector('[data-testid="chat--composer--attach-modal-modal"]'),
    ).not.toBeNull();
    expect(send).not.toHaveBeenCalled();
  });
});
