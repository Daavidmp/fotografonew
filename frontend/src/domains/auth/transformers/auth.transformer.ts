import { errorDetail, errorStatus } from "~/shared/transformers/apiError.transformer";

const MIN_PASSWORD_LENGTH = 8;
const EMAIL_SHAPE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const HTTP_UNAUTHORIZED = 401;
const HTTP_CONFLICT = 409;

const EXPERIENCE_LEVELS = ["BEGINNER", "PRACTICING", "ADVANCED"] as const;

export interface LoginValues {
  email: string;
  password: string;
}

export interface RegisterValues extends LoginValues {
  displayName: string;
  experienceLevel: string;
}

/** Field name → already-translated message; an empty object means the form is valid. */
export type FieldErrors = Partial<Record<keyof RegisterValues, string>>;

function validateEmailAndPassword(values: LoginValues, i18n: I18nLike): FieldErrors {
  const errors: FieldErrors = {};
  if (!EMAIL_SHAPE.test(values.email.trim())) errors.email = i18n.t("auth.errors.emailInvalid");
  if (!values.password) errors.password = i18n.t("auth.errors.passwordRequired");
  return errors;
}

export function validateLogin(values: LoginValues, i18n: I18nLike): FieldErrors {
  return validateEmailAndPassword(values, i18n);
}

export function validateRegister(values: RegisterValues, i18n: I18nLike): FieldErrors {
  const errors = validateEmailAndPassword(values, i18n);
  if (!values.displayName.trim()) errors.displayName = i18n.t("auth.errors.nameRequired");
  if (values.password && values.password.length < MIN_PASSWORD_LENGTH) {
    errors.password = i18n.t("auth.errors.passwordTooShort", { min: MIN_PASSWORD_LENGTH });
  }
  return errors;
}

/** The message a form shows when the backend refused it. */
export function authErrorMessage(error: unknown, i18n: I18nLike): string {
  const status = errorStatus(error);
  if (status === HTTP_UNAUTHORIZED) return i18n.t("auth.errors.invalidCredentials");
  if (status === HTTP_CONFLICT) return i18n.t("auth.errors.emailTaken");
  return errorDetail(error) ?? i18n.t("generic.errors.unknown");
}

export function experienceOptions(i18n: I18nLike): OptionsCollection {
  return EXPERIENCE_LEVELS.map((level) => ({
    id: level,
    label: i18n.t(`auth.experience.${level}`),
  }));
}
