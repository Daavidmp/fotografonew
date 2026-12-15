import { errorDetail } from "~/shared/transformers/apiError.transformer";
import type {
  GuideAspect,
  MyAttemptDto,
  ReferenceDetailDto,
  ReferenceDifficulty,
  ReferenceKind,
  ReferenceSummaryDto,
} from "../services/references.service";

const KINDS: ReferenceKind[] = ["FILM", "PAINTING", "PHOTOGRAPHER"];
const DIFFICULTIES: ReferenceDifficulty[] = ["BEGINNER", "INTERMEDIATE", "ADVANCED"];
/** The order guides are shown in, whatever order the backend sent them. */
const ASPECTS: GuideAspect[] = ["LIGHT", "LENS", "EXPOSURE", "COLOR", "COMPOSITION"];

export interface ReferenceCardView {
  id: string;
  title: string;
  description: string;
  imageUrl: string;
  kindLabel: string;
  difficultyLabel: string;
  favorite: boolean;
}

export interface GuideGroupView {
  aspect: GuideAspect;
  label: string;
  bodies: string[];
}

export interface ReferenceDetailView extends ReferenceCardView {
  guideGroups: GuideGroupView[];
}

export interface AttemptView {
  id: string;
  photoUrl: string | null;
  createdLabel: string;
}

export function toKindOptions(i18n: I18nLike): OptionsCollection {
  return KINDS.map((kind) => ({ id: kind, label: i18n.t(`references.kinds.${kind}`) }));
}

export function toDifficultyOptions(i18n: I18nLike): OptionsCollection {
  return DIFFICULTIES.map((difficulty) => ({
    id: difficulty,
    label: i18n.t(`references.difficulties.${difficulty}`),
  }));
}

export function toReferenceCard(dto: ReferenceSummaryDto, i18n: I18nLike): ReferenceCardView {
  return {
    id: dto.id,
    title: dto.title,
    description: dto.description,
    imageUrl: dto.imageUrl,
    kindLabel: i18n.t(`references.kinds.${dto.kind}`),
    difficultyLabel: i18n.t(`references.difficulties.${dto.difficulty}`),
    favorite: dto.favorite,
  };
}

/** Guides grouped by aspect (several guides can share one), in the fixed aspect order; empty aspects are left out. */
export function toReferenceDetail(dto: ReferenceDetailDto, i18n: I18nLike): ReferenceDetailView {
  const guideGroups = ASPECTS.map((aspect) => ({
    aspect,
    label: i18n.t(`references.aspects.${aspect}`),
    bodies: dto.guides.filter((guide) => guide.aspect === aspect).map((guide) => guide.body),
  })).filter((group) => group.bodies.length > 0);
  return { ...toReferenceCard(dto, i18n), guideGroups };
}

export function toAttemptView(dto: MyAttemptDto, i18n: I18nLike): AttemptView {
  return {
    id: dto.id,
    photoUrl: dto.photoUrl,
    createdLabel: i18n.d ? i18n.d(dto.createdAt, "dateTime") : dto.createdAt,
  };
}

/** Inline message for a refused attempt: the backend's own explanation, else a generic one. */
export function attemptErrorMessage(error: unknown, i18n: I18nLike): string {
  return errorDetail(error) ?? i18n.t("references.errors.attempt");
}
