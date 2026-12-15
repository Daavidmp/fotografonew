// @vitest-environment node
import { describe, expect, it } from "vitest";
import type { ReferenceDetailDto } from "../services/references.service";
import {
  attemptErrorMessage,
  toAttemptView,
  toDifficultyOptions,
  toKindOptions,
  toReferenceCard,
  toReferenceDetail,
} from "./references.transformer";

const i18n: I18nLike = {
  t: (key) => key,
  te: () => true,
  d: (value, format) => `${String(value)}|${format}`,
};

const dto: ReferenceDetailDto = {
  id: "r1",
  title: "Blade Runner",
  kind: "FILM",
  description: "d",
  imageUrl: "https://img/1",
  difficulty: "ADVANCED",
  favorite: true,
  guides: [
    { aspect: "COLOR", body: "Naranja y azul" },
    { aspect: "LIGHT", body: "Contraluz" },
    { aspect: "COLOR", body: "Niebla" },
  ],
};

describe("references transformer", () => {
  it("should translate the kind and the difficulty of a card", () => {
    expect(toReferenceCard(dto, i18n)).toMatchObject({
      kindLabel: "references.kinds.FILM",
      difficultyLabel: "references.difficulties.ADVANCED",
      favorite: true,
    });
  });

  it("should group the guides by aspect in a fixed order and leave out the empty aspects", () => {
    const groups = toReferenceDetail(dto, i18n).guideGroups;

    expect(groups.map((group) => group.aspect)).toEqual(["LIGHT", "COLOR"]);
    expect(groups[1]?.bodies).toEqual(["Naranja y azul", "Niebla"]);
    expect(groups[0]?.label).toBe("references.aspects.LIGHT");
  });

  it("should format the date of an attempt and keep a missing photo as null", () => {
    expect(
      toAttemptView(
        {
          id: "a",
          referenceId: "r1",
          referenceTitle: "T",
          photoId: "p",
          photoUrl: null,
          photoUrlExpiresAt: null,
          createdAt: "2026-12-01",
        },
        i18n,
      ),
    ).toEqual({ id: "a", photoUrl: null, createdLabel: "2026-12-01|dateTime" });
  });

  it("should offer the three kinds and three difficulties", () => {
    expect(toKindOptions(i18n).map((option) => option.id)).toEqual([
      "FILM",
      "PAINTING",
      "PHOTOGRAPHER",
    ]);
    expect(toDifficultyOptions(i18n).map((option) => option.id)).toEqual([
      "BEGINNER",
      "INTERMEDIATE",
      "ADVANCED",
    ]);
  });

  it("should prefer the backend's explanation for a refused attempt", () => {
    expect(
      attemptErrorMessage({ response: { status: 422, data: { detail: "Foto no válida" } } }, i18n),
    ).toBe("Foto no válida");
    expect(attemptErrorMessage(new Error("x"), i18n)).toBe("references.errors.attempt");
  });
});
