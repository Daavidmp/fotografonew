import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/references.service";
import type { ReferenceSummaryDto } from "../services/references.service";
import ReferencesPage from "./ReferencesPage.vue";

vi.mock("../services/references.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

const reference = (id: string): ReferenceSummaryDto => ({
  id,
  title: `Ref ${id}`,
  kind: "PAINTING",
  description: "d",
  imageUrl: `https://img/${id}`,
  difficulty: "BEGINNER",
  favorite: false,
});

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(ReferencesPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

const byId = (wrapper: Awaited<ReturnType<typeof mountPage>>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("ReferencesPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(service.fetchReferences).mockResolvedValue([reference("a")]);
    vi.mocked(service.fetchFavoriteReferences).mockResolvedValue([reference("f")]);
  });

  it("should list the references with a lazy image and their translated kind", async () => {
    const wrapper = await mountPage();

    expect(byId(wrapper, "references--page--item-a-title-txt").text()).toBe("Ref a");
    expect(byId(wrapper, "references--page--item-a-image-misc").attributes("loading")).toBe("lazy");
    expect(byId(wrapper, "references--page--item-a-kind-txt").text()).toBe("Pintura");
  });

  it("should filter by kind through the backend", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "references--page--kind-select").trigger("click");
    await byId(wrapper, "references--page--kind-option-FILM-btn").trigger("click");
    await flushPromises();

    expect(service.fetchReferences).toHaveBeenLastCalledWith({
      kind: "FILM",
      difficulty: undefined,
      page: 0,
      size: 12,
    });
  });

  it("should show the favourites in their tab", async () => {
    const wrapper = await mountPage();

    await byId(wrapper, "references--page--tabs-favorites-btn").trigger("click");
    await flushPromises();

    expect(byId(wrapper, "references--page--item-f-title-txt").exists()).toBe(true);
  });
});
