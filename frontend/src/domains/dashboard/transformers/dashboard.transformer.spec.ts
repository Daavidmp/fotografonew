// @vitest-environment node
import { describe, expect, it } from "vitest";
import { greeting, quickActions } from "./dashboard.transformer";

const i18n: I18nLike = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: () => true,
};

describe("dashboard.transformer", () => {
  it.each([
    [0, "morning"],
    [11, "morning"],
    [12, "afternoon"],
    [19, "afternoon"],
    [20, "evening"],
    [23, "evening"],
  ])("should greet at %i h as the %s", (hour, period) => {
    expect(greeting(hour, "Ana García", i18n)).toBe(`dashboard.greeting.${period}:{"name":"Ana"}`);
  });

  it("should greet by the first name only, however many names there are or however many spaces", () => {
    expect(greeting(9, "  Luis   Miguel Pérez ", i18n)).toContain('"name":"Luis"');
  });

  it("should still greet someone whose name is not known yet", () => {
    expect(greeting(9, "", i18n)).toContain('"name":""');
  });

  it("should offer the four everyday shortcuts to a student", () => {
    expect(quickActions(false, i18n).map((action) => action.id)).toEqual([
      "new-correction",
      "lessons",
      "challenges",
      "teachers",
    ]);
  });

  it("should put the correction queue first for staff", () => {
    const [first] = quickActions(true, i18n);

    expect(first).toMatchObject({ id: "queue", to: "/corrector/queue" });
    expect(quickActions(true, i18n)).toHaveLength(5);
  });
});
