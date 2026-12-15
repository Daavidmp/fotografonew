import type { IconName } from "~/shared/components/display/UiIcon.vue";

const MORNING_UNTIL_HOUR = 12;
const AFTERNOON_UNTIL_HOUR = 20;

export interface QuickAction {
  id: string;
  label: string;
  to: string;
  icon: IconName;
}

/** The greeting for the hour of the day, with the person's first name. */
export function greeting(hour: number, displayName: string, i18n: I18nLike): string {
  const period =
    hour < MORNING_UNTIL_HOUR ? "morning" : hour < AFTERNOON_UNTIL_HOUR ? "afternoon" : "evening";
  const firstName = displayName.trim().split(/\s+/)[0] ?? "";
  return i18n.t(`dashboard.greeting.${period}`, { name: firstName });
}

/** The shortcuts to what a person does most; staff get the correction queue on top. */
export function quickActions(isStaff: boolean, i18n: I18nLike): QuickAction[] {
  const actions: QuickAction[] = [
    {
      id: "new-correction",
      label: i18n.t("dashboard.actions.newCorrection"),
      to: "/corrections/new",
      icon: "camera",
    },
    {
      id: "lessons",
      label: i18n.t("dashboard.actions.lessons"),
      to: "/lessons",
      icon: "book-open",
    },
    {
      id: "challenges",
      label: i18n.t("dashboard.actions.challenges"),
      to: "/challenges",
      icon: "target",
    },
    { id: "teachers", label: i18n.t("dashboard.actions.teachers"), to: "/teachers", icon: "users" },
  ];
  if (isStaff) {
    actions.unshift({
      id: "queue",
      label: i18n.t("dashboard.actions.queue"),
      to: "/corrector/queue",
      icon: "check",
    });
  }
  return actions;
}
