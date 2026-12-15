import type { UserDto } from "~/shared/services/auth.service";

export interface ProfileView {
  displayName: string;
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
    email: user.email,
    roleLabels: user.roles
      .filter((role) => role !== STUDENT_ROLE)
      .map((role) => i18n.t(`account.roles.${role}`)),
    experienceLabel: user.experienceLevel ? i18n.t(`auth.experience.${user.experienceLevel}`) : "",
    memberSince: i18n.d ? i18n.d(user.createdAt, "long") : user.createdAt,
  };
}
