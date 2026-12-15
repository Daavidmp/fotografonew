import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import * as photosService from "../services/photos.service";
import PhotoPicker from "./PhotoPicker.vue";

vi.mock("../services/photos.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

function chooseFile(wrapper: ReturnType<typeof mount>, file: File): Promise<void> {
  const input = wrapper.find('[data-testid="photo-picker-file-input"]');
  Object.defineProperty(input.element, "files", { value: [file], configurable: true });
  return input.trigger("change");
}

describe("PhotoPicker", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    URL.createObjectURL = vi.fn(() => "blob:preview");
    URL.revokeObjectURL = vi.fn();
  });

  it("should upload a valid photo and emit what was stored", async () => {
    vi.mocked(photosService.uploadPhoto).mockResolvedValue({
      id: "p1",
      contentType: "image/png",
      sizeBytes: 3,
      width: 800,
      height: 600,
      createdAt: "",
    });
    const wrapper = mount(PhotoPicker);

    await chooseFile(wrapper, new File(["abc"], "a.png", { type: "image/png" }));
    await flushPromises();

    expect(wrapper.emitted("uploaded")).toEqual([
      [{ id: "p1", width: 800, height: 600, contentType: "image/png" }],
    ]);
    expect(wrapper.find('[data-testid="photo-picker-preview-misc"]').exists()).toBe(true);
  });

  it("should refuse an unsupported format without calling the backend and say why", async () => {
    const wrapper = mount(PhotoPicker);

    await chooseFile(wrapper, new File(["abc"], "a.heic", { type: "image/heic" }));
    await flushPromises();

    expect(photosService.uploadPhoto).not.toHaveBeenCalled();
    expect(wrapper.emitted("uploaded")).toBeUndefined();
    expect(wrapper.find('[data-testid="photo-picker-error-txt"]').text()).toBe(
      "Solo se admiten fotos JPEG o PNG.",
    );
  });

  it("should show the backend's refusal inline when the upload fails", async () => {
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    vi.mocked(photosService.uploadPhoto).mockRejectedValue({ response: { status: 413 } });
    const wrapper = mount(PhotoPicker);

    await chooseFile(wrapper, new File(["abc"], "a.png", { type: "image/png" }));
    await flushPromises();

    expect(wrapper.find('[data-testid="photo-picker-error-txt"]').text()).toBe(
      "La foto supera los 25 MB.",
    );
  });
});
