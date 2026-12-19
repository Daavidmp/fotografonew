import { beforeEach, describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";
import AccountThemeSelect from "./AccountThemeSelect.vue";

describe("AccountThemeSelect", () => {
  beforeEach(() => {
    localStorage.clear();
    delete document.documentElement.dataset.theme;
  });

  it("should start on dark blue and switch to white, remembering the choice", async () => {
    const wrapper = mount(AccountThemeSelect, { attachTo: document.body });

    expect(wrapper.text()).toContain("Azul oscuro");
    const select = wrapper.findComponent({ name: "UiSelect" });
    select.vm.$emit("update:modelValue", "light");
    await wrapper.vm.$nextTick();

    expect(document.documentElement.dataset.theme).toBe("light");
    expect(localStorage.getItem("pn.theme")).toBe("light");
    wrapper.unmount();
  });
});
