import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia } from "pinia";
import * as service from "../services/plans.service";
import PlansPage from "./PlansPage.vue";

vi.mock("../services/plans.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/services/auth.service");

const free = {
  code: "FREE",
  name: "Gratis",
  monthlyPriceCents: 0,
  yearlyPriceCents: 0,
  currency: "EUR",
  dailyCorrectionQuota: 1,
  adFree: false,
  allLessons: false,
  trialDays: 0,
};
const premium = {
  code: "PREMIUM",
  name: "Premium",
  monthlyPriceCents: 1999,
  yearlyPriceCents: 21000,
  currency: "EUR",
  dailyCorrectionQuota: null,
  adFree: true,
  allLessons: true,
  trialDays: 7,
};
const freeMine = {
  id: null,
  planCode: "FREE",
  planName: "Gratis",
  status: null,
  interval: null,
  trialEndsAt: null,
  currentPeriodStart: null,
  currentPeriodEnd: null,
  cancelAtPeriodEnd: false,
  premium: false,
  dailyCorrectionQuota: 1,
  adFree: false,
};
const trialing = {
  ...freeMine,
  id: "s1",
  planCode: "PREMIUM",
  planName: "Premium",
  status: "TRIALING" as const,
  trialEndsAt: "2026-12-22T00:00:00Z",
  currentPeriodEnd: "2027-01-15T00:00:00Z",
  premium: true,
  dailyCorrectionQuota: null,
};

async function mountPage() {
  const wrapper = mount(PlansPage, {
    global: { plugins: [createPinia()] },
    attachTo: document.body,
  });
  await flushPromises();
  return wrapper;
}

describe("PlansPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    document.body.innerHTML = "";
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    vi.mocked(service.fetchPlans).mockResolvedValue([free, premium]);
    vi.mocked(service.fetchMySubscription).mockResolvedValue(freeMine);
  });

  it("should show the prices, the free plan with ads and unlimited quota, and my effective free plan", async () => {
    const wrapper = await mountPage();

    expect(wrapper.find('[data-testid="plans--current--name-txt"]').text()).toBe("Plan gratuito");
    expect(wrapper.find('[data-testid="plans--plan-PREMIUM-price-txt"]').text()).toMatch(
      /^19,99\s€ \/ mes$/,
    );
    expect(wrapper.find('[data-testid="plans--plan-FREE-price-txt"]').text()).toBe("Gratis");
    expect(wrapper.find('[data-testid="plans--plan-FREE-quota-txt"]').text()).toContain(
      "1 corrección al día",
    );
    expect(wrapper.find('[data-testid="plans--plan-FREE-feature-0-txt"]').text()).toBe(
      "Con anuncios",
    );
    expect(wrapper.find('[data-testid="plans--plan-PREMIUM-quota-txt"]').text()).toContain(
      "Sin límite",
    );
    expect(wrapper.find('[data-testid="plans--current--cancel-btn"]').exists()).toBe(false);
  });

  it("should start the trial and then show my new plan", async () => {
    vi.mocked(service.startSubscription).mockResolvedValue(trialing);
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="plans--plan-PREMIUM-try-btn"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-testid="plans--current--name-txt"]').text()).toBe("Premium");
    expect(wrapper.find('[data-testid="plans--page--message-txt"]').text()).toBe(
      "Tu prueba ha empezado.",
    );
    expect(wrapper.find('[data-testid="plans--plan-PREMIUM-try-btn"]').exists()).toBe(false);
  });

  it("should explain a 402 inline and keep the free plan", async () => {
    vi.mocked(service.startSubscription).mockRejectedValue({ response: { status: 402 } });
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="plans--plan-PREMIUM-try-btn"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-testid="plans--page--message-txt"]').text()).toContain(
      "pago todavía no está disponible",
    );
    expect(wrapper.find('[data-testid="plans--current--name-txt"]').text()).toBe("Plan gratuito");
  });

  it("should cancel only after the person confirms in the modal", async () => {
    vi.mocked(service.fetchMySubscription).mockResolvedValue(trialing);
    vi.mocked(service.cancelSubscription).mockResolvedValue({
      ...trialing,
      cancelAtPeriodEnd: true,
    });
    const wrapper = await mountPage();

    await wrapper.find('[data-testid="plans--current--cancel-btn"]').trigger("click");
    expect(service.cancelSubscription).not.toHaveBeenCalled();
    document.querySelector<HTMLElement>('[data-testid="plans--page--cancel-confirm-btn"]')!.click();
    await flushPromises();

    expect(service.cancelSubscription).toHaveBeenCalledOnce();
    expect(wrapper.find('[data-testid="plans--current--cancelling-txt"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="plans--current--cancel-btn"]').exists()).toBe(false);
    wrapper.unmount();
  });
});
