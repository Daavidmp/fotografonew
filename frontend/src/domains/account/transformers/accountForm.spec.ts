// @vitest-environment node
import { describe, expect, it } from "vitest";
import {
  accountFormFrom,
  maskEmail,
  toAccountUpdate,
  validateAccountForm,
} from "./account.transformer";

const i18n: I18nLike = { t: (key) => key, te: () => true };

const user = {
  id: "u",
  email: "ana@mail.com",
  displayName: "Ana",
  experienceLevel: "PRACTICING",
  roles: ["STUDENT"],
  createdAt: "2026-12-01T00:00:00Z",
};

describe("account form", () => {
  it("should hide the email except its first letter and its domain", () => {
    expect(maskEmail("ana@mail.com")).toBe("a••@mail.com");
    expect(maskEmail("alexandra.gomez@mail.com")).toBe("a••••••@mail.com");
  });

  it("should send nothing when nothing changed", () => {
    expect(toAccountUpdate(accountFormFrom(user), user, "clave")).toBeNull();
  });

  it("should send only the fields that changed, always with the current password", () => {
    const values = {
      ...accountFormFrom(user),
      displayName: " Ana Gil ",
      email: "ANA.GIL@mail.com",
    };

    expect(toAccountUpdate(values, user, "clave")).toEqual({
      currentPassword: "clave",
      displayName: "Ana Gil",
      email: "ana.gil@mail.com",
    });
  });

  it("should include the new password when one is written", () => {
    const values = {
      ...accountFormFrom(user),
      newPassword: "nueva-clave-1",
      repeatPassword: "nueva-clave-1",
    };

    expect(toAccountUpdate(values, user, "clave")).toEqual({
      currentPassword: "clave",
      newPassword: "nueva-clave-1",
    });
  });

  it("should refuse an empty name, a bad email, a short password and a repeat that differs", () => {
    const errors = validateAccountForm(
      {
        displayName: " ",
        email: "ana",
        experienceLevel: "",
        newPassword: "corta",
        repeatPassword: "otra",
      },
      i18n,
    );

    expect(Object.keys(errors).sort()).toEqual([
      "displayName",
      "email",
      "newPassword",
      "repeatPassword",
    ]);
  });

  it("should accept the untouched form", () => {
    expect(validateAccountForm(accountFormFrom(user), i18n)).toEqual({});
  });
});
