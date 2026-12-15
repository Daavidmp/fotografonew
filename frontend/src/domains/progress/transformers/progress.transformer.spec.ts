// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { ProgressDto } from "../services/progress.service";
import { badgeIcon, toProgressView, toXpEntryView } from "./progress.transformer";

const i18n: I18nLike = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: (key) => key !== "progress.sources.UNKNOWN",
  d: (value, format) => `${format}(${String(value)})`,
};

const dto = (over: Partial<ProgressDto> = {}): ProgressDto => ({
  totalXp: 150,
  level: { number: 2, name: "Aprendiz", minXp: 100, nextLevelMinXp: 300 },
  xpToNextLevel: 150,
  streakDays: 3,
  badges: [
    {
      code: "B1",
      name: "Primera",
      description: "d",
      icon: "camera",
      awardedAt: "2026-12-01T00:00:00Z",
    },
  ],
  availableBadges: [
    { code: "B2", name: "Racha", description: "d", icon: "mystery", awardedAt: null },
  ],
  ...over,
});

describe("progress.transformer", () => {
  it("should measure the bar inside the current level", () => {
    const view = toProgressView(dto(), i18n);

    expect(view.barValue).toBe(50);
    expect(view.barMax).toBe(200);
    expect(view.nextLevelLabel).toBe('progress.xpToNext:{"xp":150}');
  });

  it("should fill the bar and say so when there is no next level", () => {
    const view = toProgressView(
      dto({
        xpToNextLevel: null,
        level: { number: 9, name: "Maestro", minXp: 900, nextLevelMinXp: null },
      }),
      i18n,
    );

    expect(view.barValue).toBe(view.barMax);
    expect(view.nextLevelLabel).toBe("progress.maxLevel");
  });

  it("should split earned and pending badges, dating only the earned ones", () => {
    const view = toProgressView(dto(), i18n);

    expect(view.earnedBadges[0]).toMatchObject({ earned: true, icon: "camera" });
    expect(view.earnedBadges[0]?.earnedLabel).toContain("long(2026-12-01");
    expect(view.pendingBadges[0]).toMatchObject({ earned: false, icon: "award", earnedLabel: "" });
  });

  it.each([
    ["sun", "sparkles"],
    ["trophy", "trophy"],
    ["nope", "award"],
  ])("should map the backend icon %s to %s", (name, expected) => {
    expect(badgeIcon(name)).toBe(expected);
  });

  it("should translate the XP source and fall back to the raw one when unknown", () => {
    const base = { id: 1, amount: 10, sourceId: null, createdAt: "2026-12-01T00:00:00Z" };

    expect(toXpEntryView({ ...base, sourceType: "LESSON" }, i18n)).toMatchObject({
      amountLabel: "+10 XP",
      sourceLabel: "progress.sources.LESSON",
    });
    expect(toXpEntryView({ ...base, sourceType: "UNKNOWN" }, i18n).sourceLabel).toBe("UNKNOWN");
  });
});
