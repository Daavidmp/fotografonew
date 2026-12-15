// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { LessonDetailDto, LessonItemDto } from "../services/lessons.service";
import {
  formatDuration,
  toLessonCard,
  toLessonDetail,
  toLevelOptions,
  toTopicOptions,
} from "./lessons.transformer";

const i18n: I18nLike = {
  t: (key) => key,
  te: () => true,
  d: (value, format) => `${String(value)}|${format}`,
};

const item: LessonItemDto = {
  id: "l1",
  instructorId: "i1",
  title: "Luz",
  description: "Aprende la luz",
  level: "BEGINNER",
  durationSeconds: 600,
  thumbnailUrl: null,
  premiumOnly: true,
  locked: true,
  status: "PUBLISHED",
  publishedAt: "2026-12-01T00:00:00Z",
  topics: ["LIGHT", "UNKNOWN"],
  progress: { positionSeconds: 150, completed: false },
  favorite: true,
};

const detail: LessonDetailDto = {
  ...item,
  locked: false,
  videoUrl: "https://v/1.mp4",
  createdAt: "",
  updatedAt: "",
  chapters: [
    { position: 2, title: "B", startSeconds: 125 },
    { position: 1, title: "A", startSeconds: 0 },
  ],
};

describe("lessons transformer", () => {
  it("should format seconds as mm:ss without wrapping the minutes at an hour", () => {
    expect(formatDuration(65)).toBe("01:05");
    expect(formatDuration(3725)).toBe("62:05");
    expect(formatDuration(-3)).toBe("00:00");
  });

  it("should build a card with translated level, topic names, lock and progress percent", () => {
    const card = toLessonCard(item, i18n, { LIGHT: "Luz" });

    expect(card).toMatchObject({
      levelLabel: "lessons.levels.BEGINNER",
      durationLabel: "10:00",
      topics: ["Luz", "UNKNOWN"],
      locked: true,
      premium: true,
      progressPercent: 25,
      completed: false,
    });
  });

  it("should show 100% when completed and 0% when never watched", () => {
    expect(
      toLessonCard({ ...item, progress: { positionSeconds: 600, completed: true } }, i18n)
        .progressPercent,
    ).toBe(100);
    expect(toLessonCard({ ...item, progress: null }, i18n).progressPercent).toBe(0);
  });

  it("should sort chapters, resume from the saved position and drop the video when locked", () => {
    const view = toLessonDetail(detail, i18n);

    expect(view.chapters.map((chapter) => chapter.startLabel)).toEqual(["00:00", "02:05"]);
    expect(view.resumeSeconds).toBe(150);
    expect(view.videoUrl).toBe("https://v/1.mp4");
    expect(toLessonDetail({ ...detail, locked: true }, i18n).videoUrl).toBeNull();
  });

  it("should not resume a completed lesson", () => {
    expect(
      toLessonDetail({ ...detail, progress: { positionSeconds: 600, completed: true } }, i18n)
        .resumeSeconds,
    ).toBe(0);
  });

  it("should build the level and topic options in order", () => {
    expect(toLevelOptions(i18n).map((option) => option.id)).toEqual([
      "BEGINNER",
      "INTERMEDIATE",
      "ADVANCED",
    ]);
    expect(
      toTopicOptions([
        { code: "B", name: "Beta", sortOrder: 2 },
        { code: "A", name: "Alfa", sortOrder: 1 },
      ]),
    ).toEqual([
      { id: "A", label: "Alfa" },
      { id: "B", label: "Beta" },
    ]);
  });
});
