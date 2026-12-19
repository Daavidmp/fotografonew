import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import * as service from "../services/plans.service";
import PlanAdBanner from "./PlanAdBanner.vue";

vi.mock("../services/plans.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

const mine = (adFree: boolean) =>
  ({ adFree }) as Awaited<ReturnType<typeof service.fetchMySubscription>>;

async function mountBanner() {
  const wrapper = mount(PlanAdBanner, {
    global: { plugins: [createPinia()], stubs: { RouterLink: { template: "<a><slot /></a>" } } },
  });
  await flushPromises();
  return wrapper;
}

describe("PlanAdBanner", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("should show the ad to someone on the free plan", async () => {
    vi.mocked(service.fetchMySubscription).mockResolvedValue(mine(false));

    const wrapper = await mountBanner();

    expect(wrapper.find('[data-testid="plans--ad-misc"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="plans--ad--cta-btn"]').text()).toBe("Quitar anuncios");
  });

  it("should not show any ad when the plan is ad-free", async () => {
    vi.mocked(service.fetchMySubscription).mockResolvedValue(mine(true));

    const wrapper = await mountBanner();

    expect(wrapper.find('[data-testid="plans--ad-misc"]').exists()).toBe(false);
  });
});
