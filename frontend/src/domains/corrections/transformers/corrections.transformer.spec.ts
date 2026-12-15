// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { CorrectionDto } from "../services/corrections.service";
import {
  correctionAbilities,
  requestErrorMessage,
  roundPercent,
  toCompletePayload,
  toCorrectionDetailView,
  toCorrectionSummaryView,
  toRequestPayload,
  topicOptions,
  validateDelivery,
  type DraftCrop,
} from "./corrections.transformer";

const i18n: I18nLike = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: () => true,
  d: (value, format) => `${format}:${String(value)}`,
};

const dto: CorrectionDto = {
  id: "c1",
  photoId: "p1",
  studentId: "s1",
  correctorId: "k1",
  status: "COMPLETED",
  topics: ["LIGHT", "FOCUS"],
  marks: [{ number: 1, x: 10, y: 20 }],
  note: "hola",
  requestedAt: "2026-12-01T10:00:00Z",
  acceptedAt: "2026-12-02T10:00:00Z",
  completedAt: "2026-12-03T10:00:00Z",
  suggestions: [
    { position: 1, title: "A", detail: "d", x: 30, y: 40 },
    { position: 2, title: "B", detail: null, x: null, y: null },
  ],
  crop: { x: 1, y: 2, width: 50, height: 50 },
  photo: { url: "https://files/p1", expiresAt: "" },
};

const noCrop: DraftCrop = { enabled: false, x: "", y: "", width: "", height: "" };

describe("corrections.transformer", () => {
  it("should turn a summary into a translated status, tone, topics and short date", () => {
    const view = toCorrectionSummaryView(
      {
        id: "c1",
        photoId: "p1",
        status: "REQUESTED",
        topics: ["ISO"],
        marks: 2,
        suggestions: 0,
        requestedAt: "2026-12-01",
        acceptedAt: null,
        completedAt: null,
      },
      i18n,
    );

    expect(view).toMatchObject({
      statusLabel: "corrections.status.REQUESTED",
      statusTone: "warning",
      topicLabels: ["corrections.topics.ISO"],
      requestedOn: "short:2026-12-01",
      marksCount: 2,
    });
  });

  it("should build the detail with numbered student marks and only the suggestions that have a point", () => {
    const view = toCorrectionDetailView(dto, i18n);

    expect(view.statusTone).toBe("success");
    expect(view.photoUrl).toBe("https://files/p1");
    expect(view.studentMarkers).toEqual([{ label: "1", x: 10, y: 20 }]);
    expect(view.suggestionMarkers).toEqual([{ label: "1", x: 30, y: 40 }]);
    expect(view.suggestions.map((s) => s.hasLocation)).toEqual([true, false]);
    expect(view.completedOn).toBe("short:2026-12-03T10:00:00Z");
  });

  it("should keep the detail usable when the student deleted the photo", () => {
    expect(toCorrectionDetailView({ ...dto, photo: null }, i18n).photoUrl).toBeNull();
  });

  it("should let the student cancel only a pending request", () => {
    expect(
      correctionAbilities({ ...dto, status: "REQUESTED", correctorId: null }, "s1").canCancel,
    ).toBe(true);
    expect(correctionAbilities({ ...dto, status: "IN_PROGRESS" }, "s1").canCancel).toBe(false);
    expect(
      correctionAbilities({ ...dto, status: "REQUESTED", correctorId: null }, "other").canCancel,
    ).toBe(false);
  });

  it("should offer the chat to both parties once taken and the delivery only to the assigned corrector", () => {
    const working = { ...dto, status: "IN_PROGRESS" as const };

    expect(correctionAbilities(working, "s1")).toEqual({
      canCancel: false,
      canChat: true,
      canDeliver: false,
    });
    expect(correctionAbilities(working, "k1")).toEqual({
      canCancel: false,
      canChat: true,
      canDeliver: true,
    });
    expect(correctionAbilities(working, "x")).toEqual({
      canCancel: false,
      canChat: false,
      canDeliver: false,
    });
    expect(
      correctionAbilities({ ...dto, status: "REQUESTED", correctorId: null }, "s1").canChat,
    ).toBe(false);
  });

  it("should clamp and round a tapped point to one decimal inside 0 to 100", () => {
    expect(roundPercent(12.3456)).toBe(12.3);
    expect(roundPercent(-4)).toBe(0);
    expect(roundPercent(140)).toBe(100);
  });

  it("should omit an empty note and cap the marks at three in the request payload", () => {
    const marks = [1, 2, 3, 4].map((n) => ({ x: n, y: n }));

    const payload = toRequestPayload({ photoId: "p1", topics: ["LIGHT"], marks, note: "   " });

    expect(payload).toEqual({ photoId: "p1", topics: ["LIGHT"], marks: marks.slice(0, 3) });
  });

  it("should explain only the quota refusal inline", () => {
    expect(requestErrorMessage({ response: { status: 402 } }, i18n)).toBe(
      "corrections.new.quotaExceeded",
    );
    expect(requestErrorMessage({ response: { status: 500 } }, i18n)).toBeNull();
  });

  it("should list every topic as a chip option", () => {
    expect(topicOptions(i18n)).toHaveLength(11);
  });

  it("should reject an empty delivery, a blank title and a crop that leaves the photo", () => {
    const errors = validateDelivery(
      [{ title: "  ", detail: "", x: null, y: null }],
      { enabled: true, x: "60", y: "0", width: "50", height: "10" },
      i18n,
    );

    expect(errors.titles?.[0]).toBeDefined();
    expect(errors.crop).toBe("corrections.deliver.errors.crop");
    expect(validateDelivery([], noCrop, i18n).suggestions).toBeDefined();
  });

  it("should accept a valid delivery and build the payload without empty optionals", () => {
    const suggestions = [
      { title: " Mueve ", detail: "", x: 38, y: 46.5 },
      { title: "Baja", detail: " ya ", x: null, y: null },
    ];
    const crop: DraftCrop = { enabled: true, x: "44", y: "12", width: "50", height: "64" };

    expect(validateDelivery(suggestions, crop, i18n)).toEqual({});
    expect(toCompletePayload(suggestions, crop)).toEqual({
      suggestions: [
        { title: "Mueve", x: 38, y: 46.5 },
        { title: "Baja", detail: "ya" },
      ],
      crop: { x: 44, y: 12, width: 50, height: 64 },
    });
    expect(toCompletePayload(suggestions, noCrop).crop).toBeUndefined();
  });
});
