// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  fetchNotifications,
  fetchUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
  NOTIFICATIONS_URLS,
} from "./notifications.service";

vi.mock("~/shared/services/httpClient", () => ({ apiService: { get: vi.fn(), post: vi.fn() } }));

describe("notifications.service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: [] } as never);
    vi.mocked(apiService.post).mockResolvedValue({ data: undefined } as never);
  });

  it("should list with the filter and the page", async () => {
    await fetchNotifications(true, 1, 20);

    expect(apiService.get).toHaveBeenCalledWith(NOTIFICATIONS_URLS.collection, {
      params: { unreadOnly: true, page: 1, size: 20 },
    });
  });

  it("should unwrap the unread counter and not toast a failed poll", async () => {
    vi.mocked(apiService.get).mockResolvedValue({ data: { count: 4 } } as never);

    expect(await fetchUnreadCount()).toBe(4);
    expect(apiService.get).toHaveBeenCalledWith(NOTIFICATIONS_URLS.unreadCount, {
      signal: undefined,
      skipFeedbackInterceptor: true,
    });
  });

  it("should post the read marks to their endpoints", async () => {
    await markNotificationRead("n1");
    await markAllNotificationsRead();

    expect(apiService.post).toHaveBeenNthCalledWith(1, "/api/notifications/n1/read");
    expect(apiService.post).toHaveBeenNthCalledWith(2, NOTIFICATIONS_URLS.readAll);
  });
});
