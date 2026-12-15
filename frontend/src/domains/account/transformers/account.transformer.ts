import type { AccountUpdatePayload } from "../services/account.service";
import type { UserDto } from "~/shared/services/auth.service";

export interface ProfileView {
  displayName: string;
  /** Profile photo, `null` shows the initials. */
  avatarUrl: string | null;
  /** Masked (`a••@mail.com`): the full address is shown only behind the password. */
  email: string;
  /** Translated role names, the plain student role left out (it is what everyone is). */
  roleLabels: string[];
  /** Translated experience level, or an empty string when none was declared. */
  experienceLabel: string;
  memberSince: string;
}

const STUDENT_ROLE = "STUDENT";

export function toProfileView(user: UserDto, i18n: I18nLike): ProfileView {
  return {
    displayName: user.displayName,
    avatarUrl: user.avatarUrl ?? null,
    email: maskEmail(user.email),
    roleLabels: user.roles
      .filter((role) => role !== STUDENT_ROLE)
      .map((role) => i18n.t(`account.roles.${role}`)),
    experienceLabel: user.experienceLevel ? i18n.t(`auth.experience.${user.experienceLevel}`) : "",
    memberSince: i18n.d ? i18n.d(user.createdAt, "long") : user.createdAt,
  };
}

/** "ana@mail.com" → "a••@mail.com": enough to recognise the account without showing it to whoever is looking. */
export function maskEmail(email: string): string {
  const at = email.indexOf("@");
  if (at <= 0) return "•••";
  return `${email[0]}${"•".repeat(Math.min(Math.max(at - 1, 2), 6))}${email.slice(at)}`;
}

export const EXPERIENCE_LEVELS = ["BEGINNER", "PRACTICING", "ADVANCED"] as const;

export function levelOptions(i18n: I18nLike): OptionsCollection {
  return EXPERIENCE_LEVELS.map((level) => ({
    id: level,
    label: i18n.t(`auth.experience.${level}`),
  }));
}

export interface AccountFormValues {
  displayName: string;
  email: string;
  experienceLevel: string;
  newPassword: string;
  repeatPassword: string;
}

export type AccountFormErrors = Partial<Record<keyof AccountFormValues, string>>;

export function accountFormFrom(user: UserDto): AccountFormValues {
  return {
    displayName: user.displayName,
    email: user.email,
    experienceLevel: user.experienceLevel ?? "",
    newPassword: "",
    repeatPassword: "",
  };
}

const MIN_PASSWORD = 8;
const MAX_NAME = 80;
const EMAIL_FORMAT = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

export function validateAccountForm(values: AccountFormValues, i18n: I18nLike): AccountFormErrors {
  const errors: AccountFormErrors = {};
  const name = values.displayName.trim();
  if (!name) errors.displayName = i18n.t("auth.errors.nameRequired");
  else if (name.length > MAX_NAME)
    errors.displayName = i18n.t("account.details.errors.nameTooLong");
  if (!EMAIL_FORMAT.test(values.email.trim()))
    errors.email = i18n.t("account.details.errors.email");
  if (values.newPassword && values.newPassword.length < MIN_PASSWORD) {
    errors.newPassword = i18n.t("account.details.errors.passwordShort", { min: MIN_PASSWORD });
  }
  if (values.newPassword !== values.repeatPassword) {
    errors.repeatPassword = i18n.t("account.details.errors.passwordMismatch");
  }
  return errors;
}

/** What differs from the saved user, ready for `updateAccount`; `null` when nothing changed. */
export function toAccountUpdate(
  values: AccountFormValues,
  user: UserDto,
  currentPassword: string,
): AccountUpdatePayload | null {
  const payload: AccountUpdatePayload = { currentPassword };
  const name = values.displayName.trim();
  const email = values.email.trim().toLowerCase();
  if (name !== user.displayName) payload.displayName = name;
  if (email !== user.email) payload.email = email;
  if (values.experienceLevel && values.experienceLevel !== user.experienceLevel) {
    payload.experienceLevel = values.experienceLevel;
  }
  if (values.newPassword) payload.newPassword = values.newPassword;
  return Object.keys(payload).length > 1 ? payload : null;
}
