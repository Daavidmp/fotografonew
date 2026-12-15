import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import type { TeacherDetailDto } from "../services/bookings.service";
import TeacherProfilePage from "./TeacherProfilePage.vue";
import { push } from "~/shared/infrastructure/navigation";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/services/httpClient", () => ({ isRequestCancelled: () => false }));
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/domains/chat", () => ({
  ChatOpenButton: {
    props: ["userId"],
    template: '<button data-testid="chat-stub" :data-user="userId" />',
  },
}));
vi.mock("vue-router", async (importOriginal) => ({
  ...(await importOriginal<typeof import("vue-router")>()),
  useRoute: () => ({ params: { id: "t1" } }),
}));

const teacher = (overrides: Partial<TeacherDetailDto> = {}): TeacherDetailDto => ({
  userId: "t1",
  displayName: "Luis",
  headline: "Retratista",
  bio: "Bio",
  sessionPriceCents: 3000,
  sessionMinutes: 30,
  topics: ["LIGHT"],
  openSlots: [
    {
      id: "s1",
      staffId: "t1",
      startsAt: "2026-12-20T12:00:00Z",
      endsAt: "2026-12-20T12:30:00Z",
      status: "OPEN",
    },
  ],
  ...overrides,
});

async function mountPage(dto = teacher()) {
  vi.mocked(service.fetchTeacher).mockResolvedValue(dto);
  setActivePinia(createPinia());
  const wrapper = mount(TeacherProfilePage, { attachTo: document.body });
  await flushPromises();
  return wrapper;
}

const find = (testid: string) => document.body.querySelector(`[data-testid="${testid}"]`);

async function pickSlotAndConfirm(wrapper: Awaited<ReturnType<typeof mountPage>>) {
  await wrapper.find('[data-testid="teacher--slots--slot-s1-btn"]').trigger("click");
  (find("teacher--confirm--submit-btn") as HTMLElement).click();
  await flushPromises();
}

describe("TeacherProfilePage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    document.body.innerHTML = "";
    vi.spyOn(console, "error").mockImplementation(() => undefined);
  });

  it("should show the profile, the free slots and the chat button for the teacher", async () => {
    const wrapper = await mountPage();

    expect(wrapper.find('[data-testid="teacher--page--headline-txt"]').text()).toBe("Retratista");
    expect(wrapper.find('[data-testid="teacher--slots--slot-s1-btn"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="chat-stub"]').attributes("data-user")).toBe("t1");
  });

  it("should explain that booking is impossible when the teacher has no price", async () => {
    const wrapper = await mountPage(teacher({ sessionPriceCents: null }));

    expect(wrapper.find('[data-testid="teacher--page--no-price-txt"]').exists()).toBe(true);
    expect(wrapper.find('[data-testid="teacher--slots--slot-s1-btn"]').exists()).toBe(false);
  });

  it("should book the chosen slot with the note and go to my bookings highlighting it", async () => {
    const wrapper = await mountPage();
    vi.mocked(service.createBooking).mockResolvedValue({ id: "b9" } as never);
    await wrapper.find('[data-testid="teacher--slots--slot-s1-btn"]').trigger("click");
    const note = find("teacher--confirm--note-input") as HTMLTextAreaElement;
    note.value = " Quiero trabajar la luz ";
    note.dispatchEvent(new Event("input"));
    (find("teacher--confirm--submit-btn") as HTMLElement).click();
    await flushPromises();

    expect(service.createBooking).toHaveBeenCalledWith("s1", "Quiero trabajar la luz");
    expect(push).toHaveBeenCalledWith({ path: "/bookings", query: { highlight: "b9" } });
  });

  it("should refresh the slots and warn inline when the slot was already taken", async () => {
    const wrapper = await mountPage();
    vi.mocked(service.createBooking).mockRejectedValue({ response: { status: 409 } });
    vi.mocked(service.fetchTeacher).mockResolvedValue(teacher({ openSlots: [] }));

    await pickSlotAndConfirm(wrapper);

    expect(wrapper.find('[data-testid="teacher--page--book-error-txt"]').text()).toContain(
      "Ese hueco ya se lo han llevado",
    );
    expect(wrapper.find('[data-testid="teacher--slots--slot-s1-btn"]').exists()).toBe(false);
    expect(push).not.toHaveBeenCalled();
  });

  it("should keep the modal open with the backend's reason on a 422", async () => {
    const wrapper = await mountPage();
    vi.mocked(service.createBooking).mockRejectedValue({
      response: { status: 422, data: { detail: "No puedes reservar tu propio hueco" } },
    });

    await pickSlotAndConfirm(wrapper);

    expect(find("teacher--confirm--error-txt")?.textContent).toBe(
      "No puedes reservar tu propio hueco",
    );
  });
});
