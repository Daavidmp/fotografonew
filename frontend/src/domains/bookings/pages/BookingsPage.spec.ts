import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import type { BookingDto } from "../services/bookings.service";
import BookingsPage from "./BookingsPage.vue";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRoute: () => ({ query: { highlight: "b1" } }),
}));

const booking = (overrides: Partial<BookingDto> = {}): BookingDto => ({
  id: "b1",
  slotId: "s1",
  status: "PENDING_PAYMENT",
  startsAt: "2026-12-20T10:00:00Z",
  endsAt: "2026-12-20T10:30:00Z",
  priceCents: 2500,
  currency: "EUR",
  meetingUrl: null,
  note: null,
  createdAt: new Date().toISOString(),
  cancelledAt: null,
  student: { id: "u1", displayName: "Ana", active: true },
  teacher: { id: "u2", displayName: "Luis", active: true },
  paymentId: "p1",
  ...overrides,
});

async function mountPage(bookings: BookingDto[]) {
  vi.mocked(service.fetchMyBookings).mockResolvedValue(bookings);
  setActivePinia(createPinia());
  const wrapper = mount(BookingsPage, { attachTo: document.body });
  await flushPromises();
  return wrapper;
}

const find = (testid: string) => document.body.querySelector(`[data-testid="${testid}"]`);

describe("BookingsPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    document.body.innerHTML = "";
  });

  it("should warn that payment is pending, count down and say payment is not available, with no pay button", async () => {
    const wrapper = await mountPage([booking()]);

    expect(wrapper.find('[data-testid="bookings--list--pending-notice-b1-txt"]').text()).toBe(
      "Pendiente de pago: se libera en 15 minutos.",
    );
    expect(wrapper.find('[data-testid="bookings--list--countdown-b1-txt"]').text()).toMatch(
      /\d\d:\d\d/,
    );
    expect(
      wrapper.find('[data-testid="bookings--list--payment-unavailable-b1-txt"]').exists(),
    ).toBe(true);
    expect(wrapper.find('[data-testid="bookings--list--pay-b1-btn"]').exists()).toBe(false);
  });

  it("should show the video call link only for a confirmed booking that has one", async () => {
    const wrapper = await mountPage([
      booking({ status: "CONFIRMED", meetingUrl: "https://meet.example/x" }),
    ]);

    expect(wrapper.find('[data-testid="bookings--list--meeting-b1-btn"]').attributes("href")).toBe(
      "https://meet.example/x",
    );
    expect(wrapper.find('[data-testid="bookings--list--pending-b1-misc"]').exists()).toBe(false);
  });

  it("should highlight the booking named in the query", async () => {
    const wrapper = await mountPage([booking(), booking({ id: "b2" })]);

    expect(wrapper.find('[data-testid="bookings--list--item-b1-misc"]').classes()).toContain(
      "ring-2",
    );
    expect(wrapper.find('[data-testid="bookings--list--item-b2-misc"]').classes()).not.toContain(
      "ring-2",
    );
  });

  it("should ask for confirmation before cancelling and then cancel", async () => {
    const wrapper = await mountPage([booking()]);
    vi.mocked(service.cancelBooking).mockResolvedValue(booking({ status: "CANCELLED" }));

    await wrapper.find('[data-testid="bookings--list--cancel-b1-btn"]').trigger("click");
    expect(service.cancelBooking).not.toHaveBeenCalled();
    (find("bookings--cancel--confirm-btn") as HTMLElement).click();
    await flushPromises();

    expect(service.cancelBooking).toHaveBeenCalledWith("b1");
    expect(find("bookings--cancel-modal")).toBeNull();
    expect(wrapper.find('[data-testid="bookings--list--status-b1-txt"]').text()).toBe("Cancelada");
  });

  it("should keep the modal open and explain inline when it is too late for a refund", async () => {
    const wrapper = await mountPage([booking({ status: "CONFIRMED" })]);
    vi.mocked(service.cancelBooking).mockRejectedValue({
      response: {
        status: 422,
        data: { detail: "Solo puedes cancelar hasta 24 horas antes del inicio" },
      },
    });
    vi.spyOn(console, "error").mockImplementation(() => undefined);

    await wrapper.find('[data-testid="bookings--list--cancel-b1-btn"]').trigger("click");
    (find("bookings--cancel--confirm-btn") as HTMLElement).click();
    await flushPromises();

    expect(find("bookings--cancel--error-txt")?.textContent).toBe(
      "Solo puedes cancelar hasta 24 horas antes del inicio",
    );
  });
});
