import { errorDetail, errorStatus } from "~/shared/transformers/apiError.transformer";
import type {
  ChallengeCategory,
  ChallengeDetailDto,
  ChallengeSummaryDto,
  MySubmissionDto,
} from "../services/challenges.service";

const CATEGORIES: ChallengeCategory[] = [
  "PORTRAIT",
  "LANDSCAPE",
  "STREET",
  "NIGHT",
  "MACRO",
  "FREE",
];

const HTTP_FORBIDDEN = 403;
const HTTP_CONFLICT = 409;
const HTTP_UNPROCESSABLE = 422;

export interface ChallengeCardView {
  id: string;
  title: string;
  description: string;
  categoryLabel: string;
  xpLabel: string;
  /** Empty when the challenge declares no estimate. */
  minutesLabel: string;
  thumbnailUrl: string | null;
  lessonId: string | null;
  locked: boolean;
  /** "Level 3", shown next to the padlock; empty when nothing is required. */
  requiredLevelLabel: string;
  submitted: boolean;
}

export interface TipView {
  title: string;
  body: string;
}

export interface ChallengeDetailView extends ChallengeCardView {
  tips: TipView[];
}

export interface SubmissionView {
  id: string;
  challengeId: string;
  challengeTitle: string;
  photoUrl: string | null;
  statusLabel: string;
  xpLabel: string;
  submittedLabel: string;
}

export function toCategoryOptions(i18n: I18nLike): OptionsCollection {
  return CATEGORIES.map((category) => ({
    id: category,
    label: i18n.t(`challenges.categories.${category}`),
  }));
}

const xpLabel = (xp: number, i18n: I18nLike) => i18n.t("challenges.xp", { xp });

export function toChallengeCard(dto: ChallengeSummaryDto, i18n: I18nLike): ChallengeCardView {
  return {
    id: dto.id,
    title: dto.title,
    description: dto.description,
    categoryLabel: i18n.t(`challenges.categories.${dto.category}`),
    xpLabel: xpLabel(dto.xpReward, i18n),
    minutesLabel: dto.estimatedMinutes
      ? i18n.t("challenges.minutes", { minutes: dto.estimatedMinutes })
      : "",
    thumbnailUrl: dto.thumbnailUrl,
    lessonId: dto.lessonId,
    locked: dto.locked,
    requiredLevelLabel: dto.locked
      ? i18n.t("challenges.requiredLevel", { level: dto.minLevel })
      : "",
    submitted: dto.submitted,
  };
}

export function toChallengeDetail(dto: ChallengeDetailDto, i18n: I18nLike): ChallengeDetailView {
  return {
    ...toChallengeCard(dto, i18n),
    tips: dto.tips.map((tip) => ({ title: tip.title, body: tip.body })),
  };
}

export function toSubmissionView(dto: MySubmissionDto, i18n: I18nLike): SubmissionView {
  return {
    id: dto.id,
    challengeId: dto.challengeId,
    challengeTitle: dto.challengeTitle,
    photoUrl: dto.photoUrl,
    statusLabel: i18n.t(`challenges.status.${dto.status}`),
    xpLabel: xpLabel(dto.xpAwarded, i18n),
    submittedLabel: i18n.d ? i18n.d(dto.submittedAt, "dateTime") : dto.submittedAt,
  };
}

/** Inline message for a refused submission: level too low, already sent or photo not valid. */
export function submitErrorMessage(error: unknown, i18n: I18nLike): string {
  switch (errorStatus(error)) {
    case HTTP_FORBIDDEN:
      return i18n.t("challenges.errors.locked");
    case HTTP_CONFLICT:
      return i18n.t("challenges.errors.alreadySubmitted");
    case HTTP_UNPROCESSABLE:
      return errorDetail(error) ?? i18n.t("challenges.errors.invalidPhoto");
    default:
      return i18n.t("generic.errors.unknown");
  }
}
