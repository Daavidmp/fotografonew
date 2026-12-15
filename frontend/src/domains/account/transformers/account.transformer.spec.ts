// @vitest-environment node
import { describe, expect, it } from "vitest";
import { toProfileView } from "./account.transformer";

const i18n: I18nLike = {
  t: (key) => key,
  te: () => true,
  d: (value, format) => `${format}:${String(value)}`,
};

const user = {
  id: "u",
  email: "ana@mail.com",
  displayName: "Ana",
  experienceLevel: "PRACTICING",
  roles: ["STUDENT", "CORRECTOR"],
  createdAt: "2026-12-01T00:00:00Z",
};

describe("account.transformer", () => {
  it("should translate the staff roles and leave the plain student role out", () => {
    expect(toProfileView(user, i18n).roleLabels).toEqual(["account.roles.CORRECTOR"]);
  });

  it("should translate the experience level and format the join date through the named format", () => {
    const view = toProfileView(user, i18n);

    expect(view.experienceLabel).toBe("auth.experience.PRACTICING");
    expect(view.memberSince).toBe("long:2026-12-01T00:00:00Z");
  });

  it("should leave the experience empty when none was declared", () => {
    expect(toProfileView({ ...user, experienceLevel: null }, i18n).experienceLabel).toBe("");
  });

  it("should still work without a date formatter, which is optional on the i18n surface", () => {
    expect(toProfileView(user, { t: i18n.t, te: i18n.te }).memberSince).toBe(
      "2026-12-01T00:00:00Z",
    );
  });
});
