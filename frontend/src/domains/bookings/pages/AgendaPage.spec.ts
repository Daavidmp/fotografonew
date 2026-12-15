import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import AgendaPage from "./AgendaPage.vue";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));

async function mountPage() {
  setActivePinia(createPinia());
  vi.mocked(service.fetchStaffProfile).mockRejectedValue({ response: { status: 404 } });
  vi.mocked(service.fetchMySlots).mockResolvedValue([]);
  vi.mocked(service.fetchTeachingBookings).mockResolvedValue([]);
  vi.spyOn(console, "error").mockImplementation(() => undefined);
  const wrapper = mount(AgendaPage);
  await flushPromises();
  return wrapper;
}

describe("AgendaPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should show an empty profile form, not an error, when the teacher has no profile yet", async () => {
    const wrapper = await mountPage();

    expect(wrapper.find('[data-testid="agenda--profile--headline-input"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="agenda--profile--state-error-misc"]').exists()).toBe(false);
  });

  it("should save the price in cents from the euros typed", async () => {
    const wrapper = await mountPage();
    vi.mocked(service.saveStaffProfile).mockResolvedValue({
      userId: "u1",
      headline: "Retratista",
      bio: null,
      acceptsCorrections: false,
      acceptsBookings: true,
      sessionPriceCents: 2550,
      sessionMinutes: 60,
      topics: [],
    });

    await wrapper.find('[data-testid="agenda--profile--headline-input"]').setValue("Retratista");
    await wrapper.find('[data-testid="agenda--profile--price-input"]').setValue("25,50");
    await wrapper.find('[data-testid="agenda--profile--form-misc"]').trigger("submit");
    await flushPromises();

    expect(service.saveStaffProfile).toHaveBeenCalledWith(
      expect.objectContaining({ headline: "Retratista", sessionPriceCents: 2550 }),
    );
  });

  it("should publish the slots as ISO instants and show an overlap inline", async () => {
    const wrapper = await mountPage();
    vi.mocked(service.addSlots).mockRejectedValue({ response: { status: 409 } });

    await wrapper.find('[data-testid="agenda--page--tabs-slots-btn"]').trigger("click");
    await flushPromises();
    await wrapper.find('[data-testid="agenda--slots--start-0-input"]').setValue("2026-12-20T10:00");
    await wrapper.find('[data-testid="agenda--slots--end-0-input"]').setValue("2026-12-20T10:30");
    await wrapper.find('[data-testid="agenda--slots--form-misc"]').trigger("submit");
    await flushPromises();

    expect(service.addSlots).toHaveBeenCalledWith([
      {
        startsAt: new Date(2026, 11, 20, 10, 0).toISOString(),
        endsAt: new Date(2026, 11, 20, 10, 30).toISOString(),
      },
    ]);
    expect(wrapper.find('[data-testid="agenda--slots--error-txt"]').text()).toContain("choca");
  });
});
