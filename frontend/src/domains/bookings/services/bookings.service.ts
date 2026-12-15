import { apiService } from "~/shared/services/httpClient";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const BOOKINGS_URLS = {
  teachers: "/api/teachers",
  teacher: (id: string) => `/api/teachers/${id}`,
  bookings: "/api/bookings",
  myBookings: "/api/bookings/mine",
  cancel: (id: string) => `/api/bookings/${id}/cancel`,
  complete: (id: string) => `/api/bookings/${id}/complete`,
  noShow: (id: string) => `/api/bookings/${id}/no-show`,
  meetingUrl: (id: string) => `/api/bookings/${id}/meeting-url`,
  staffProfile: "/api/staff/me",
  staffSlots: "/api/staff/me/slots",
  staffSlot: (id: string) => `/api/staff/me/slots/${id}`,
  staffBookings: "/api/staff/me/bookings",
} as const;

export type BookingStatusDto =
  | "PENDING_PAYMENT"
  | "CONFIRMED"
  | "COMPLETED"
  | "CANCELLED"
  | "NO_SHOW";
export type SlotStatusDto = "OPEN" | "BOOKED" | "CANCELLED";

export interface TeacherSummaryDto {
  userId: string;
  displayName: string;
  headline: string;
  /** `null` = price not set yet (nobody can book). */
  sessionPriceCents: number | null;
  sessionMinutes: number;
  topics: string[];
  nextSlotAt: string | null;
  /** Profile photo, `null` when none. */
  avatarUrl?: string | null;
}

export interface SlotDto {
  id: string;
  staffId: string;
  startsAt: string;
  endsAt: string;
  status: SlotStatusDto;
}

export interface TeacherDetailDto {
  userId: string;
  displayName: string;
  headline: string;
  bio: string | null;
  sessionPriceCents: number | null;
  sessionMinutes: number;
  topics: string[];
  openSlots: SlotDto[];
  avatarUrl?: string | null;
}

export interface PersonRefDto {
  id: string;
  displayName: string;
  active: boolean;
}

export interface BookingDto {
  id: string;
  slotId: string;
  status: BookingStatusDto;
  startsAt: string;
  endsAt: string;
  priceCents: number;
  currency: string;
  meetingUrl: string | null;
  note: string | null;
  createdAt: string;
  cancelledAt: string | null;
  student: PersonRefDto;
  teacher: PersonRefDto;
  /** Only present on the response that creates the booking. */
  paymentId: string | null;
}

export interface StaffProfileDto {
  userId: string;
  headline: string;
  bio: string | null;
  acceptsCorrections: boolean;
  acceptsBookings: boolean;
  sessionPriceCents: number | null;
  sessionMinutes: number;
  topics: string[];
}

export interface StaffProfileRequest {
  headline: string;
  bio: string | null;
  acceptsCorrections: boolean;
  acceptsBookings: boolean;
  sessionPriceCents: number | null;
  sessionMinutes: number;
  topics: string[];
}

export interface MySlotDto {
  id: string;
  startsAt: string;
  endsAt: string;
  status: SlotStatusDto;
  bookingId: string | null;
  bookingStatus: BookingStatusDto | null;
}

export interface SlotIntervalDto {
  startsAt: string;
  endsAt: string;
}

export interface PageParams {
  page?: number;
  size?: number;
}

export async function fetchTeachers(
  params: PageParams & { topic?: string },
  signal?: AbortSignal,
): Promise<TeacherSummaryDto[]> {
  return (
    await apiService.get<TeacherSummaryDto[]>(BOOKINGS_URLS.teachers, {
      params: { ...params },
      signal,
    })
  ).data;
}

export async function fetchTeacher(id: string, signal?: AbortSignal): Promise<TeacherDetailDto> {
  return (await apiService.get<TeacherDetailDto>(BOOKINGS_URLS.teacher(id), { signal })).data;
}

/** 409 (slot taken) and 422 (own slot, no price) are explained inline by the booking form, so no toast. */
export async function createBooking(slotId: string, note: string | null): Promise<BookingDto> {
  return (
    await apiService.post<BookingDto>(
      BOOKINGS_URLS.bookings,
      { slotId, note },
      { skipFeedbackInterceptor: true },
    )
  ).data;
}

export async function fetchMyBookings(
  params: PageParams = {},
  signal?: AbortSignal,
): Promise<BookingDto[]> {
  return (
    await apiService.get<BookingDto[]>(BOOKINGS_URLS.myBookings, { params: { ...params }, signal })
  ).data;
}

/** 422 (too late for a refund) is shown inline next to the booking. */
export async function cancelBooking(id: string): Promise<BookingDto> {
  return (
    await apiService.post<BookingDto>(BOOKINGS_URLS.cancel(id), undefined, {
      skipFeedbackInterceptor: true,
    })
  ).data;
}

/** 404 means "no profile yet" for a new staff member: the agenda tells that apart, so no toast. */
export async function fetchStaffProfile(signal?: AbortSignal): Promise<StaffProfileDto> {
  return (
    await apiService.get<StaffProfileDto>(BOOKINGS_URLS.staffProfile, {
      signal,
      skipFeedbackInterceptor: true,
    })
  ).data;
}

/** A 400 (unknown topic, invalid data) is shown inline in the form. */
export async function saveStaffProfile(body: StaffProfileRequest): Promise<StaffProfileDto> {
  return (
    await apiService.put<StaffProfileDto>(BOOKINGS_URLS.staffProfile, body, {
      skipFeedbackInterceptor: true,
    })
  ).data;
}

export async function fetchMySlots(signal?: AbortSignal): Promise<MySlotDto[]> {
  return (await apiService.get<MySlotDto[]>(BOOKINGS_URLS.staffSlots, { signal })).data;
}

/** 400 (bad range) and 409 (overlap) are shown inline in the slot form. */
export async function addSlots(slots: SlotIntervalDto[]): Promise<SlotDto[]> {
  return (
    await apiService.post<SlotDto[]>(
      BOOKINGS_URLS.staffSlots,
      { slots },
      { skipFeedbackInterceptor: true },
    )
  ).data;
}

export async function removeSlot(id: string): Promise<void> {
  await apiService.delete<void>(BOOKINGS_URLS.staffSlot(id), { skipFeedbackInterceptor: true });
}

export async function fetchTeachingBookings(
  params: PageParams = {},
  signal?: AbortSignal,
): Promise<BookingDto[]> {
  return (
    await apiService.get<BookingDto[]>(BOOKINGS_URLS.staffBookings, {
      params: { ...params },
      signal,
    })
  ).data;
}

/** The teacher's actions on a booking: a 409/422 (not started yet, changed state) is shown inline. */
export async function completeBooking(id: string): Promise<BookingDto> {
  return (
    await apiService.post<BookingDto>(BOOKINGS_URLS.complete(id), undefined, {
      skipFeedbackInterceptor: true,
    })
  ).data;
}

export async function markNoShow(id: string): Promise<BookingDto> {
  return (
    await apiService.post<BookingDto>(BOOKINGS_URLS.noShow(id), undefined, {
      skipFeedbackInterceptor: true,
    })
  ).data;
}

export async function setMeetingUrl(id: string, url: string): Promise<BookingDto> {
  return (
    await apiService.put<BookingDto>(
      BOOKINGS_URLS.meetingUrl(id),
      { url },
      { skipFeedbackInterceptor: true },
    )
  ).data;
}
