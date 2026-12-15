import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as navigation from "~/shared/infrastructure/navigation";
import * as service from "../services/corrections.service";
import CorrectorQueuePage from "./CorrectorQueuePage.vue";

vi.mock("../services/corrections.service", async (original) => ({
  ...(await original<typeof service>()),
  fetchQueue: vi.fn(),
  acceptCorrection: vi.fn(),
}));
vi.mock("~/domains/photos", () => ({
  PhotoImage: { template: "<i />" },
  PhotoPicker: { template: "<i />" },
}));
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/shared/services/auth.service");

const summary = (id: string) => ({
  id,
  photoId: `p-${id}`,
  status: "REQUESTED" as const,
  topics: ["LIGHT" as const],
  marks: 0,
  suggestions: 0,
  requestedAt: "2026-12-01T10:00:00Z",
  acceptedAt: null,
  completedAt: null,
});

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(CorrectorQueuePage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("CorrectorQueuePage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should list the free requests with their topics", async () => {
    vi.mocked(service.fetchQueue).mockResolvedValue([summary("a")]);

    const wrapper = await mountPage();

    expect(byId(wrapper, "corrections--queue--item-a-topics-txt").text()).toBe("Luz");
  });

  it("should show the empty state when nobody is waiting", async () => {
    vi.mocked(service.fetchQueue).mockResolvedValue([]);

    const wrapper = await mountPage();

    expect(byId(wrapper, "corrections--queue--state-empty-title-txt").text()).toBe(
      "No hay peticiones pendientes",
    );
  });

  it("should take a request and open it", async () => {
    vi.mocked(service.fetchQueue).mockResolvedValue([summary("a")]);
    vi.mocked(service.acceptCorrection).mockResolvedValue({} as service.CorrectionDto);
    const wrapper = await mountPage();

    await byId(wrapper, "corrections--queue--item-a-accept-btn").trigger("click");
    await flushPromises();

    expect(service.acceptCorrection).toHaveBeenCalledWith("a");
    expect(navigation.push).toHaveBeenCalledWith("/corrections/a");
  });

  it("should refresh the list and warn inline when another corrector took it first", async () => {
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    vi.mocked(service.fetchQueue)
      .mockResolvedValueOnce([summary("a"), summary("b")])
      .mockResolvedValueOnce([summary("b")]);
    vi.mocked(service.acceptCorrection).mockRejectedValue({ response: { status: 409 } });
    const wrapper = await mountPage();

    await byId(wrapper, "corrections--queue--item-a-accept-btn").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "corrections--queue--conflict-txt").text()).toBe(
      "Otro corrector se te adelantó. Hemos actualizado la lista.",
    );
    expect(byId(wrapper, "corrections--queue--item-a-accept-btn").exists()).toBe(false);
    expect(navigation.push).not.toHaveBeenCalled();
  });
});
