import { describe, expect, it } from "vitest";
import { mount } from "@vue/test-utils";
import UiSelect from "./UiSelect.vue";

const LONG = [
  "Encuadre",
  "Luz",
  "Enfoque",
  "Color",
  "Retoque",
  "Exposición",
  "ISO",
  "Apertura",
].map((label, index) => ({ id: `t${index}`, label }));

function mountSelect(options = LONG, modelValue = "") {
  return mount(UiSelect, {
    props: { id: "topic", options, modelValue, testidPrefix: "topic" },
    attachTo: document.body,
  });
}

describe("UiSelect", () => {
  it("should offer a search box when the list is long and filter ignoring accents and case", async () => {
    const wrapper = mountSelect();

    await wrapper.find('[data-testid="topic-select"]').trigger("click");
    await wrapper.find('[data-testid="topic-search"]').setValue("EXPOSICION");

    const labels = wrapper.findAll('[role="option"]').map((option) => option.text());
    expect(labels).toEqual(["Exposición"]);
    wrapper.unmount();
  });

  it("should say so when nothing matches", async () => {
    const wrapper = mountSelect();

    await wrapper.find('[data-testid="topic-select"]').trigger("click");
    await wrapper.find('[data-testid="topic-search"]').setValue("zzz");

    expect(wrapper.find('[data-testid="topic-empty-txt"]').text()).toBe(
      "Nada coincide con lo que buscas.",
    );
    wrapper.unmount();
  });

  it("should pick the first match with Enter from the search box", async () => {
    const wrapper = mountSelect();

    await wrapper.find('[data-testid="topic-select"]').trigger("click");
    const search = wrapper.find('[data-testid="topic-search"]');
    await search.setValue("ape");
    await search.trigger("keydown", { key: "Enter" });

    expect(wrapper.emitted("update:modelValue")).toEqual([["t7"]]);
    wrapper.unmount();
  });

  it("should leave a short list without a search box", async () => {
    const wrapper = mountSelect(LONG.slice(0, 3));

    await wrapper.find('[data-testid="topic-select"]').trigger("click");

    expect(wrapper.find('[data-testid="topic-search"]').exists()).toBe(false);
    wrapper.unmount();
  });
});
