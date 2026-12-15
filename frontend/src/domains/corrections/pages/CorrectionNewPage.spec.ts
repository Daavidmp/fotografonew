import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as navigation from "~/shared/infrastructure/navigation";
import * as service from "../services/corrections.service";
import CorrectionNewPage from "./CorrectionNewPage.vue";

vi.mock("../services/corrections.service", async (original) => ({
  ...(await original<typeof service>()),
  requestCorrection: vi.fn(),
}));
vi.mock("~/domains/photos", () => ({
  PhotoImage: { template: "<i />" },
  PhotoPicker: {
    emits: ["uploaded"],
    template: `<button data-testid="picker-stub" @click="$emit('uploaded', { id: 'p1', width: 200, height: 100, contentType: 'image/png' })" />`,
  },
}));
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/shared/services/auth.service");

type Wrapper = ReturnType<typeof mountPage>;
function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  return mount(CorrectionNewPage, { global: { plugins: [pinia] } });
}
const byId = (wrapper: Wrapper, id: string) => wrapper.find(`[data-testid="${id}"]`);

async function chooseAndTap(wrapper: Wrapper, taps: Array<[number, number]>) {
  await byId(wrapper, "picker-stub").trigger("click");
  const surface = byId(wrapper, "corrections--new--marks-surface-btn");
  vi.spyOn(surface.element, "getBoundingClientRect").mockReturnValue({
    left: 0,
    top: 0,
    width: 200,
    height: 100,
  } as DOMRect);
  for (const [x, y] of taps) await surface.trigger("click", { clientX: x, clientY: y });
}

describe("CorrectionNewPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should ask for a photo before sending anything", async () => {
    const wrapper = mountPage();

    await byId(wrapper, "corrections--new--submit-btn").trigger("submit");
    await wrapper.find("form").trigger("submit");

    expect(byId(wrapper, "corrections--new--photo-error-txt").text()).toBe(
      "Elige una foto para continuar.",
    );
    expect(service.requestCorrection).not.toHaveBeenCalled();
  });

  it("should send photo, topics, marks as percentages and note, then open the correction", async () => {
    vi.mocked(service.requestCorrection).mockResolvedValue({ id: "c9" } as service.CorrectionDto);
    const wrapper = mountPage();

    await chooseAndTap(wrapper, [
      [100, 50],
      [50, 25],
    ]);
    await byId(wrapper, "corrections--new--topic-LIGHT-btn").trigger("click");
    await byId(wrapper, "corrections--new--note-input").setValue(" más cielo ");
    await wrapper.find("form").trigger("submit");
    await flushPromises();

    expect(service.requestCorrection).toHaveBeenCalledWith({
      photoId: "p1",
      topics: ["LIGHT"],
      marks: [
        { x: 50, y: 50 },
        { x: 25, y: 25 },
      ],
      note: "más cielo",
    });
    expect(navigation.push).toHaveBeenCalledWith("/corrections/c9");
  });

  it("should ignore a fourth mark and let the person remove one", async () => {
    const wrapper = mountPage();

    await chooseAndTap(wrapper, [
      [10, 10],
      [20, 20],
      [30, 30],
      [40, 40],
    ]);
    expect(byId(wrapper, "corrections--new--marks-student-3-misc").exists()).toBe(true);
    expect(byId(wrapper, "corrections--new--marks-student-4-misc").exists()).toBe(false);

    await byId(wrapper, "corrections--new--mark-1-remove-btn").trigger("click");
    expect(byId(wrapper, "corrections--new--marks-student-3-misc").exists()).toBe(false);
  });

  it("should toggle a topic chip on and off", async () => {
    const wrapper = mountPage();
    const chip = byId(wrapper, "corrections--new--topic-FOCUS-btn");

    await chip.trigger("click");
    expect(chip.attributes("aria-pressed")).toBe("true");
    await chip.trigger("click");
    expect(chip.attributes("aria-pressed")).toBe("false");
  });

  it("should explain the exhausted monthly quota inline with a link to the plans", async () => {
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    vi.mocked(service.requestCorrection).mockRejectedValue({ response: { status: 402 } });
    const wrapper = mountPage();

    await byId(wrapper, "picker-stub").trigger("click");
    await wrapper.find("form").trigger("submit");
    await flushPromises();

    expect(byId(wrapper, "corrections--new--quota-txt").text()).toContain("corrección gratuita");
    expect(byId(wrapper, "corrections--new--quota-plans-btn").attributes("href")).toBe("/plans");
    expect(navigation.push).not.toHaveBeenCalled();
  });
});
