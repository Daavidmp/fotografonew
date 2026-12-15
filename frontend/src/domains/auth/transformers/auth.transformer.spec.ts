// @vitest-environment node
import { describe, expect, it } from "vitest";
import {
  authErrorMessage,
  experienceOptions,
  validateLogin,
  validateRegister,
} from "./auth.transformer";

// A stub that echoes the key (and its params), so the assertions name the message the code chose.
const i18n: I18nLike = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: () => true,
};

const failure = (status: number, detail?: string) => ({ response: { status, data: { detail } } });

describe("auth.transformer", () => {
  describe("validateLogin", () => {
    it("should accept a well-formed email and a password", () => {
      expect(validateLogin({ email: "ana@mail.com", password: "x" }, i18n)).toEqual({});
    });

    it("should reject a malformed email and an empty password", () => {
      expect(validateLogin({ email: "ana@", password: "" }, i18n)).toEqual({
        email: "auth.errors.emailInvalid",
        password: "auth.errors.passwordRequired",
      });
    });
  });

  describe("validateRegister", () => {
    const valid = {
      email: "ana@mail.com",
      password: "clave-segura-1",
      displayName: "Ana",
      experienceLevel: "BEGINNER",
    };

    it("should accept a complete form", () => {
      expect(validateRegister(valid, i18n)).toEqual({});
    });

    it("should require a name and at least 8 characters, saying the minimum", () => {
      expect(validateRegister({ ...valid, displayName: "  ", password: "corta" }, i18n)).toEqual({
        displayName: "auth.errors.nameRequired",
        password: 'auth.errors.passwordTooShort:{"min":8}',
      });
    });

    it("should not complain twice about an empty password", () => {
      expect(validateRegister({ ...valid, password: "" }, i18n).password).toBe(
        "auth.errors.passwordRequired",
      );
    });
  });

  describe("authErrorMessage", () => {
    it("should explain a 401 as wrong credentials and a 409 as a taken email", () => {
      expect(authErrorMessage(failure(401), i18n)).toBe("auth.errors.invalidCredentials");
      expect(authErrorMessage(failure(409), i18n)).toBe("auth.errors.emailTaken");
    });

    it("should show the backend's own explanation for other refusals, such as a weak password", () => {
      expect(
        authErrorMessage(failure(400, "La contraseña debe tener al menos 8 caracteres"), i18n),
      ).toBe("La contraseña debe tener al menos 8 caracteres");
    });

    it("should fall back to the generic message when there is nothing to say", () => {
      expect(authErrorMessage(new Error("offline"), i18n)).toBe("generic.errors.unknown");
    });
  });

  it("should list the three experience levels with translated labels", () => {
    expect(experienceOptions(i18n)).toEqual([
      { id: "BEGINNER", label: "auth.experience.BEGINNER" },
      { id: "PRACTICING", label: "auth.experience.PRACTICING" },
      { id: "ADVANCED", label: "auth.experience.ADVANCED" },
    ]);
  });
});
