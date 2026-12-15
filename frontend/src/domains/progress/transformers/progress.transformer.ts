import type { IconName } from "~/shared/components/display/UiIcon.vue";
import type { BadgeDto, ProgressDto, XpEntryDto } from "../services/progress.service";

export interface BadgeView {
  code: string;
  name: string;
  description: string;
  icon: IconName;
  earned: boolean;
  /** Translated "Earned on <date>", empty for a pending badge. */
  earnedLabel: string;
}

export interface ProgressView {
  levelLabel: string;
  levelName: string;
  totalXpLabel: string;
  /** Translated "N XP to go", or the top-level message. */
  nextLevelLabel: string;
  /** XP earned inside the current level and what the level is worth: the bar's value and max. */
  barValue: number;
  barMax: number;
  streakDays: number;
  streakLabel: string;
  earnedBadges: BadgeView[];
  pendingBadges: BadgeView[];
}

export interface XpEntryView {
  id: number;
  amountLabel: string;
  sourceLabel: string;
  dateLabel: string;
}

/** The backend names its icons after what they depict; the kernel set is closed, so each maps to the nearest one. */
const BADGE_ICONS: Record<string, IconName> = {
  camera: "camera",
  target: "target",
  sun: "sparkles",
  film: "film",
  flame: "flame",
  trophy: "trophy",
};

export function badgeIcon(name: string): IconName {
  return BADGE_ICONS[name] ?? "award";
}

function toBadgeView(dto: BadgeDto, i18n: I18nLike): BadgeView {
  const earned = dto.awardedAt !== null;
  return {
    code: dto.code,
    name: dto.name,
    description: dto.description,
    icon: badgeIcon(dto.icon),
    earned,
    earnedLabel: earned
      ? i18n.t("progress.badges.earnedOn", {
          date: i18n.d ? i18n.d(dto.awardedAt!, "long") : dto.awardedAt,
        })
      : "",
  };
}

export function toProgressView(dto: ProgressDto, i18n: I18nLike): ProgressView {
  const { level, xpToNextLevel } = dto;
  const isTop = level.nextLevelMinXp === null || xpToNextLevel === null;
  const barMax = isTop ? 1 : level.nextLevelMinXp! - level.minXp;
  return {
    levelLabel: i18n.t("progress.level", { number: level.number }),
    levelName: level.name,
    totalXpLabel: i18n.t("progress.xpTotal", { xp: dto.totalXp }),
    nextLevelLabel: isTop
      ? i18n.t("progress.maxLevel")
      : i18n.t("progress.xpToNext", { xp: xpToNextLevel }),
    barValue: isTop ? 1 : Math.min(barMax, Math.max(0, dto.totalXp - level.minXp)),
    barMax,
    streakDays: dto.streakDays,
    streakLabel: i18n.t("progress.streak", { count: dto.streakDays }, dto.streakDays),
    earnedBadges: dto.badges.map((badge) => toBadgeView(badge, i18n)),
    pendingBadges: dto.availableBadges.map((badge) => toBadgeView(badge, i18n)),
  };
}

export function toXpEntryView(dto: XpEntryDto, i18n: I18nLike): XpEntryView {
  const key = `progress.sources.${dto.sourceType}`;
  return {
    id: dto.id,
    amountLabel: `${dto.amount > 0 ? "+" : ""}${dto.amount} XP`,
    sourceLabel: i18n.te(key) ? i18n.t(key) : dto.sourceType,
    dateLabel: i18n.d ? i18n.d(dto.createdAt, "dateTime") : dto.createdAt,
  };
}
