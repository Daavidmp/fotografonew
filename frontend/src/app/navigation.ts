import type { IconName } from "~/shared/components/display/UiIcon.vue";

export interface NavEntry {
  /** Unique: a duplicate id is a gate failure. Also the `data-testid` discriminator. */
  id: string;
  /** i18n key under `nav.*`. */
  labelKey: string;
  to: string;
  icon: IconName;
  /** Shown only to correctors, instructors and admins. */
  staffOnly?: boolean;
  /** In the mobile bottom bar; the rest are reached from "More" and from the desktop sidebar. */
  primary?: boolean;
}

export const NAV_ENTRIES: NavEntry[] = [
  { id: "home", labelKey: "nav.home", to: "/", icon: "home", primary: true },
  {
    id: "corrections",
    labelKey: "nav.corrections",
    to: "/corrections",
    icon: "camera",
    primary: true,
  },
  { id: "chat", labelKey: "nav.chat", to: "/chat", icon: "message-circle", primary: true },
  { id: "lessons", labelKey: "nav.lessons", to: "/lessons", icon: "book-open", primary: true },
  { id: "challenges", labelKey: "nav.challenges", to: "/challenges", icon: "target" },
  { id: "references", labelKey: "nav.references", to: "/references", icon: "film" },
  { id: "progress", labelKey: "nav.progress", to: "/progress", icon: "trophy" },
  { id: "teachers", labelKey: "nav.teachers", to: "/teachers", icon: "users" },
  { id: "plans", labelKey: "nav.plans", to: "/plans", icon: "credit-card" },
  {
    id: "corrector",
    labelKey: "nav.corrector",
    to: "/corrector/queue",
    icon: "check",
    staffOnly: true,
  },
  { id: "agenda", labelKey: "nav.agenda", to: "/staff/agenda", icon: "calendar", staffOnly: true },
  { id: "profile", labelKey: "nav.profile", to: "/profile", icon: "user", primary: true },
];
