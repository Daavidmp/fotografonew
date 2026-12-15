import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import * as service from "../services/corrections.service";
import CorrectionDetailPage from "./CorrectionDetailPage.vue";

vi.mock("../services/corrections.service", async (original) => ({
  ...(await original<typeof service>()),
  fetchCorrection: vi.fn(),
  cancelCorrection: vi.fn(),
  completeCorrection: vi.fn(),
}));
vi.mock("vue-router", async (original) => ({
  ...(await original<typeof import("vue-router")>()),
  useRoute: () => ({ params: { id: "c1" } }),
}));
vi.mock("~/domains/chat", () => ({
  ChatOpenButton: {
    props: ["correctionId"],
    template: `<button data-testid="chat-stub">{{ correctionId }}</button>`,
  },
}));
vi.mock("~/shared/services/users.service", () => ({
  fetchPublicProfiles: vi.fn(async (ids: string[]) =>
    ids.map((id) => ({ id, displayName: `Nombre ${id}`, staff: false, active: true })),
  ),
}));
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));

const base: service.CorrectionDto = {
  id: "c1",
  photoId: "p1",
  studentId: "s1",
  correctorId: null,
  status: "REQUESTED",
  topics: ["LIGHT"],
  marks: [{ number: 1, x: 10, y: 20 }],
  note: "Más cielo",
  requestedAt: "2026-12-01T10:00:00Z",
  acceptedAt: null,
  completedAt: null,
  suggestions: [],
  crop: null,
  photo: { url: "https://files/p1", expiresAt: "" },
};

async function mountAs(userId: string, dto: service.CorrectionDto) {
  vi.mocked(service.fetchCorrection).mockResolvedValue(dto);
  const pinia = createPinia();
  setActivePinia(pinia);
  const authentication = useAuthenticationStore();
  authentication.accessToken = "a";
  authentication.userInfo = {
    id: userId,
    email: "",
    displayName: "Yo",
    experienceLevel: null,
    roles: ["STUDENT"],
    createdAt: "",
  };
  const wrapper = mount(CorrectionDetailPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountAs>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("CorrectionDetailPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should show the photo, marks, topics, note and status of a pending request", async () => {
    const wrapper = await mountAs("s1", base);

    expect(byId(wrapper, "corrections--detail--photo-misc").attributes("src")).toBe(
      "https://files/p1",
    );
    expect(byId(wrapper, "corrections--detail--marks-student-1-misc").exists()).toBe(true);
    expect(byId(wrapper, "corrections--detail--topics-txt").text()).toBe("Luz");
    expect(byId(wrapper, "corrections--detail--note-txt").text()).toBe("Más cielo");
    expect(byId(wrapper, "corrections--detail--status-txt").text()).toBe("Pendiente");
    expect(byId(wrapper, "corrections--detail--student-txt").text()).toBe("Nombre s1");
  });

  it("should let the author cancel a pending request and reload it", async () => {
    vi.mocked(service.cancelCorrection).mockResolvedValue();
    const wrapper = await mountAs("s1", base);
    vi.mocked(service.fetchCorrection).mockResolvedValue({ ...base, status: "CANCELLED" });

    await byId(wrapper, "corrections--detail--cancel-btn").trigger("click");
    await flushPromises();

    expect(service.cancelCorrection).toHaveBeenCalledWith("c1");
    expect(byId(wrapper, "corrections--detail--status-txt").text()).toBe("Cancelada");
    expect(byId(wrapper, "corrections--detail--cancel-btn").exists()).toBe(false);
  });

  it("should not offer cancelling or chatting to the author before a corrector takes it", async () => {
    const wrapper = await mountAs("s1", base);

    expect(byId(wrapper, "chat-stub").exists()).toBe(false);
    expect(byId(wrapper, "corrections--detail--deliver-misc").exists()).toBe(false);
  });

  it("should show the chat button and the numbered suggestions of a completed correction", async () => {
    const wrapper = await mountAs("s1", {
      ...base,
      status: "COMPLETED",
      correctorId: "k1",
      completedAt: "2026-12-03T10:00:00Z",
      suggestions: [
        { position: 1, title: "Mueve el encuadre", detail: "A la derecha", x: 30, y: 40 },
      ],
      crop: { x: 1, y: 2, width: 50, height: 50 },
    });

    expect(byId(wrapper, "chat-stub").text()).toBe("c1");
    expect(byId(wrapper, "corrections--detail--suggestion-1-title-txt").text()).toBe(
      "Mueve el encuadre",
    );
    expect(byId(wrapper, "corrections--detail--marks-corrector-1-misc").exists()).toBe(true);
    expect(byId(wrapper, "corrections--detail--marks-crop-misc").exists()).toBe(true);
    expect(byId(wrapper, "corrections--detail--cancel-btn").exists()).toBe(false);
  });

  it("should let the assigned corrector deliver and reject an untitled suggestion first", async () => {
    vi.mocked(service.completeCorrection).mockResolvedValue(base);
    const wrapper = await mountAs("k1", { ...base, status: "IN_PROGRESS", correctorId: "k1" });
    const form = wrapper.find("form");

    await form.trigger("submit");
    expect(byId(wrapper, "corrections--detail--deliver-item-0-title-error-txt").exists()).toBe(
      true,
    );
    expect(service.completeCorrection).not.toHaveBeenCalled();

    await byId(wrapper, "corrections--detail--deliver-item-0-title-input").setValue(
      "Baja la exposición",
    );
    await form.trigger("submit");
    await flushPromises();

    expect(service.completeCorrection).toHaveBeenCalledWith("c1", {
      suggestions: [{ title: "Baja la exposición" }],
    });
  });

  it("should not show the delivery form to someone who is not the assigned corrector", async () => {
    const wrapper = await mountAs("other", { ...base, status: "IN_PROGRESS", correctorId: "k1" });

    expect(byId(wrapper, "corrections--detail--deliver-misc").exists()).toBe(false);
  });
});
