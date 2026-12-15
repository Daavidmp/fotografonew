// @vitest-environment node
import { describe, expect, it } from "vitest";
import {
  notificationTarget,
  toNotificationView,
  unreadCountLabel,
} from "./notifications.transformer";

describe("notifications.transformer", () => {
  it.each([
    ["CORRECTION_READY", { correctionId: "c1" }, "/corrections/c1"],
    ["CORRECTION_ACCEPTED", { correctionId: "c2" }, "/corrections/c2"],
    ["NEW_MESSAGE", { conversationId: "k1" }, "/chat/k1"],
    ["BADGE_AWARDED", null, "/progress"],
    ["LEVEL_UP", {}, "/progress"],
    ["BOOKING_CONFIRMED", { bookingId: "b" }, "/bookings"],
    ["SOMETHING_ELSE", { a: "b" }, null],
    ["NEW_MESSAGE", {}, null],
    ["CORRECTION_READY", null, null],
  ])("should send %s with %j to %s", (type, data, expected) => {
    expect(notificationTarget(type, data)).toBe(expected);
  });

  it("should build the view with a dateTime-formatted date and its target", () => {
    const i18n: I18nLike = {
      t: (key) => key,
      te: () => true,
      d: (value, format) => `${format}(${String(value)})`,
    };

    expect(
      toNotificationView(
        {
          id: "n1",
          type: "LEVEL_UP",
          title: "T",
          body: "B",
          data: null,
          read: false,
          readAt: null,
          createdAt: "2026-12-01T10:00:00Z",
        },
        i18n,
      ),
    ).toEqual({
      id: "n1",
      title: "T",
      body: "B",
      dateLabel: "dateTime(2026-12-01T10:00:00Z)",
      read: false,
      target: "/progress",
    });
  });

  it.each([
    [0, ""],
    [1, "1"],
    [9, "9"],
    [10, "9+"],
    [250, "9+"],
  ])("should label %i unread as '%s'", (count, label) => {
    expect(unreadCountLabel(count)).toBe(label);
  });
});
