import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/challenges.service";
import type { ChallengeDetailDto } from "../services/challenges.service";
import ChallengeDetailPage from "./ChallengeDetailPage.vue";

vi.mock("../services/challenges.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRoute: () => ({ params: { id: "c1" } }),
}));
// The picker is the photos domain's own piece; here it just hands over an uploaded photo.
vi.mock("~/domains/photos", () => ({
  PhotoPicker: {
    emits: ["uploaded"],
    template: `<button data-testid="picker-stub" @click="$emit('uploaded', { id: 'p1', width: 1, height: 1, contentType: 'image/png' })" />`,
  },
}));

const challenge = (overrides: Partial<ChallengeDetailDto> = {}): ChallengeDetailDto => ({
  id: "c1",
  title: "Hora azul",
  description: "Foto al anochecer",
  category: "NIGHT",
  minLevel: 2,
  xpReward: 150,
  estimatedMinutes: 20,
  thumbnailUrl: null,
  lessonId: "l9",
  locked: false,
  submitted: false,
  tips: [{ topicCode: null, title: "Trípode", body: "Usa uno" }],
  ...overrides,
});

async function mountPage(dto: ChallengeDetailDto) {
  vi.mocked(service.fetchChallenge).mockResolvedValue(dto);
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(ChallengeDetailPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("ChallengeDetailPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should show the tips, the XP and a link to the related lesson", async () => {
    const wrapper = await mountPage(challenge());

    expect(byId(wrapper, "challenges--tips--item-0-title-txt").text()).toBe("1. Trípode");
    expect(byId(wrapper, "challenges--detail--xp-txt").text()).toBe("+150 XP");
    expect(byId(wrapper, "challenges--detail--lesson-btn").attributes("href")).toBe("/lessons/l9");
  });

  it("should show the XP earned after sending the photo", async () => {
    vi.mocked(service.postSubmission).mockResolvedValue({
      id: "s",
      challengeId: "c1",
      photoId: "p1",
      status: "SUBMITTED",
      xpAwarded: 150,
      submittedAt: "",
    });
    const wrapper = await mountPage(challenge());

    await byId(wrapper, "picker-stub").trigger("click");
    await flushPromises();

    expect(service.postSubmission).toHaveBeenCalledWith("c1", "p1");
    expect(byId(wrapper, "challenges--submit--xp-txt").text()).toBe(
      "¡Reto enviado! Has ganado 150 XP.",
    );
  });

  it("should show the already-submitted message inline when the backend answers 409", async () => {
    vi.mocked(service.postSubmission).mockRejectedValue({ response: { status: 409 } });
    const wrapper = await mountPage(challenge());

    await byId(wrapper, "picker-stub").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "challenges--submit--error-txt").text()).toBe("Ya has enviado este reto.");
  });

  it("should show the required level instead of the form when the challenge is locked", async () => {
    const wrapper = await mountPage(challenge({ locked: true }));

    expect(byId(wrapper, "challenges--detail--locked-txt").text()).toBe("Requiere nivel 2");
    expect(byId(wrapper, "challenges--submit--form-misc").exists()).toBe(false);
  });
});
