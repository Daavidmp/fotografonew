// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  BOOKINGS_URLS,
  addSlots,
  cancelBooking,
  createBooking,
  fetchStaffProfile,
  fetchTeachers,
  removeSlot,
  setMeetingUrl,
} from "./bookings.service";

vi.mock("~/shared/services/httpClient", () => ({
  apiService: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}));

const respond = { data: "body" };

describe("bookings.service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue(respond as never);
    vi.mocked(apiService.post).mockResolvedValue(respond as never);
    vi.mocked(apiService.put).mockResolvedValue(respond as never);
    vi.mocked(apiService.delete).mockResolvedValue(respond as never);
  });

  it("should ask for teachers with the topic and page as query params and return the raw body", async () => {
    const result = await fetchTeachers({ topic: "LIGHT", page: 1, size: 12 });

    expect(apiService.get).toHaveBeenCalledWith(BOOKINGS_URLS.teachers, {
      params: { topic: "LIGHT", page: 1, size: 12 },
      signal: undefined,
    });
    expect(result).toBe("body");
  });

  it("should post the booking with the slot and the note and keep its errors for the form", async () => {
    await createBooking("s1", "hola");

    expect(apiService.post).toHaveBeenCalledWith(
      "/api/bookings",
      { slotId: "s1", note: "hola" },
      { skipFeedbackInterceptor: true },
    );
  });

  it("should post the cancellation to the booking's own url", async () => {
    await cancelBooking("b1");

    expect(apiService.post).toHaveBeenCalledWith("/api/bookings/b1/cancel", undefined, {
      skipFeedbackInterceptor: true,
    });
  });

  it("should put the meeting url as a json body", async () => {
    await setMeetingUrl("b1", "https://meet.example/x");

    expect(apiService.put).toHaveBeenCalledWith(
      "/api/bookings/b1/meeting-url",
      { url: "https://meet.example/x" },
      { skipFeedbackInterceptor: true },
    );
  });

  it("should send several slots in the list form the backend accepts", async () => {
    await addSlots([{ startsAt: "2026-12-20T10:00:00.000Z", endsAt: "2026-12-20T10:30:00.000Z" }]);

    expect(apiService.post).toHaveBeenCalledWith(
      "/api/staff/me/slots",
      { slots: [{ startsAt: "2026-12-20T10:00:00.000Z", endsAt: "2026-12-20T10:30:00.000Z" }] },
      { skipFeedbackInterceptor: true },
    );
  });

  it("should delete a slot by id", async () => {
    await removeSlot("s9");

    expect(apiService.delete).toHaveBeenCalledWith("/api/staff/me/slots/s9", {
      skipFeedbackInterceptor: true,
    });
  });

  it("should read the staff profile without a toast, since a missing profile is a normal 404", async () => {
    await fetchStaffProfile();

    expect(apiService.get).toHaveBeenCalledWith("/api/staff/me", {
      signal: undefined,
      skipFeedbackInterceptor: true,
    });
  });
});
