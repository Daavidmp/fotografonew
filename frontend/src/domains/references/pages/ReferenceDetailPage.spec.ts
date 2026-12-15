import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/references.service";
import ReferenceDetailPage from "./ReferenceDetailPage.vue";

vi.mock("../services/references.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRoute: () => ({ params: { id: "r1" } }),
}));
// The picker is the photos domain's own piece; here it just hands over an uploaded photo.
vi.mock("~/domains/photos", () => ({
  PhotoPicker: {
    emits: ["uploaded"],
    template: `<button data-testid="picker-stub" @click="$emit('uploaded', { id: 'p1', width: 1, height: 1, contentType: 'image/png' })" />`,
  },
}));

const attempt = (id: string, referenceId: string) => ({
  id,
  referenceId,
  referenceTitle: "T",
  photoId: "p",
  photoUrl: `https://img/${id}`,
  photoUrlExpiresAt: null,
  createdAt: "2026-12-01T10:00:00Z",
});

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(ReferenceDetailPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("ReferenceDetailPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchReference).mockResolvedValue({
      id: "r1",
      title: "Blade Runner",
      kind: "FILM",
      description: "d",
      imageUrl: "https://img/r1",
      difficulty: "ADVANCED",
      favorite: false,
      guides: [
        { aspect: "COLOR", body: "Naranja y azul" },
        { aspect: "LIGHT", body: "Contraluz" },
      ],
    });
    vi.mocked(service.fetchMyAttempts).mockResolvedValue([
      attempt("a1", "r1"),
      attempt("a2", "other"),
    ]);
  });

  it("should group the guides by aspect and list only my attempts at this reference", async () => {
    const wrapper = await mountPage();

    expect(byId(wrapper, "references--guides--group-LIGHT-item-0-txt").text()).toBe("Contraluz");
    expect(byId(wrapper, "references--guides--group-COLOR-title-txt").text()).toBe("Color");
    expect(byId(wrapper, "references--attempts--item-a1-misc").exists()).toBe(true);
    expect(byId(wrapper, "references--attempts--item-a2-misc").exists()).toBe(false);
  });

  it("should toggle the favourite", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "references--detail--favorite-btn").trigger("click");
    await flushPromises();

    expect(service.putReferenceFavorite).toHaveBeenCalledWith("r1");
    expect(byId(wrapper, "references--detail--favorite-btn").text()).toBe("Quitar de favoritas");
  });

  it("should send the attempt, show the XP earned and reload my attempts", async () => {
    vi.mocked(service.postAttempt).mockResolvedValue({
      id: "n",
      referenceId: "r1",
      photoId: "p1",
      xpAwarded: 50,
      createdAt: "",
    });
    const wrapper = await mountPage();

    await byId(wrapper, "picker-stub").trigger("click");
    await flushPromises();

    expect(service.postAttempt).toHaveBeenCalledWith("r1", "p1");
    expect(byId(wrapper, "references--attempt--xp-txt").text()).toBe(
      "¡Intento enviado! Has ganado 50 XP.",
    );
    expect(service.fetchMyAttempts).toHaveBeenCalledTimes(2);
  });

  it("should show the backend's reason inline when the attempt is refused", async () => {
    vi.mocked(service.postAttempt).mockRejectedValue({
      response: { status: 422, data: { detail: "Foto no válida" } },
    });
    const wrapper = await mountPage();

    await byId(wrapper, "picker-stub").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "references--attempt--error-txt").text()).toBe("Foto no válida");
  });
});
