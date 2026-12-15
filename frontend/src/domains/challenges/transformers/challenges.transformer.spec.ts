// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { ChallengeSummaryDto } from "../services/challenges.service";
import {
  submitErrorMessage,
  toCategoryOptions,
  toChallengeCard,
  toChallengeDetail,
  toSubmissionView,
} from "./challenges.transformer";

const i18n: I18nLike = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: () => true,
  d: (value, format) => `${String(value)}|${format}`,
};

const dto: ChallengeSummaryDto = {
  id: "c1",
  title: "Hora azul",
  description: "d",
  category: "NIGHT",
  minLevel: 3,
  xpReward: 150,
  estimatedMinutes: 20,
  thumbnailUrl: null,
  lessonId: "l1",
  locked: true,
  submitted: false,
};

const problem = (status: number, detail?: string) => ({ response: { status, data: { detail } } });

describe("challenges transformer", () => {
  it("should build a locked card with the XP, minutes and required level", () => {
    expect(toChallengeCard(dto, i18n)).toMatchObject({
      categoryLabel: "challenges.categories.NIGHT",
      xpLabel: 'challenges.xp:{"xp":150}',
      minutesLabel: 'challenges.minutes:{"minutes":20}',
      requiredLevelLabel: 'challenges.requiredLevel:{"level":3}',
      locked: true,
    });
  });

  it("should leave the level and minutes empty when unlocked and without estimate", () => {
    const card = toChallengeCard({ ...dto, locked: false, estimatedMinutes: null }, i18n);

    expect(card.requiredLevelLabel).toBe("");
    expect(card.minutesLabel).toBe("");
  });

  it("should keep the tips in the order received", () => {
    const view = toChallengeDetail(
      {
        ...dto,
        tips: [
          { topicCode: null, title: "1", body: "a" },
          { topicCode: "LIGHT", title: "2", body: "b" },
        ],
      },
      i18n,
    );

    expect(view.tips.map((tip) => tip.title)).toEqual(["1", "2"]);
  });

  it("should translate the status and format the date of a submission", () => {
    const view = toSubmissionView(
      {
        id: "s1",
        challengeId: "c1",
        challengeTitle: "T",
        photoId: "p",
        photoUrl: null,
        photoUrlExpiresAt: null,
        status: "REVIEWED",
        xpAwarded: 50,
        submittedAt: "2026-12-01",
      },
      i18n,
    );

    expect(view.statusLabel).toBe("challenges.status.REVIEWED");
    expect(view.submittedLabel).toBe("2026-12-01|dateTime");
  });

  it("should list the six categories", () => {
    expect(toCategoryOptions(i18n).map((option) => option.id)).toEqual([
      "PORTRAIT",
      "LANDSCAPE",
      "STREET",
      "NIGHT",
      "MACRO",
      "FREE",
    ]);
  });

  it("should explain a refused submission by status", () => {
    expect(submitErrorMessage(problem(403), i18n)).toBe("challenges.errors.locked");
    expect(submitErrorMessage(problem(409), i18n)).toBe("challenges.errors.alreadySubmitted");
    expect(submitErrorMessage(problem(422, "Foto sin cara"), i18n)).toBe("Foto sin cara");
    expect(submitErrorMessage(problem(422), i18n)).toBe("challenges.errors.invalidPhoto");
    expect(submitErrorMessage(problem(500), i18n)).toBe("generic.errors.unknown");
  });
});
