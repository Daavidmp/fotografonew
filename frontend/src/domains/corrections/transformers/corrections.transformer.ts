import { errorStatus } from "~/shared/transformers/apiError.transformer";
import { TOPICS } from "../services/corrections.service";
import type {
  CompleteCorrectionPayload,
  CorrectionDto,
  CorrectionStatus,
  CorrectionSummaryDto,
  CropDto,
  RequestCorrectionPayload,
  Topic,
} from "../services/corrections.service";

export const MAX_MARKS = 3;
export const MAX_NOTE_LENGTH = 500;
export const MAX_SUGGESTIONS = 10;
const MAX_TITLE_LENGTH = 160;
export const MAX_DETAIL_LENGTH = 1000;

type Tone = "neutral" | "accent" | "success" | "warning" | "danger";

const STATUS_TONES: Record<CorrectionStatus, Tone> = {
  REQUESTED: "warning",
  IN_PROGRESS: "accent",
  COMPLETED: "success",
  CANCELLED: "neutral",
};

/** A numbered point over a photo; `x` and `y` are percentages of its width and height. */
export interface MarkerView {
  label: string;
  x: number;
  y: number;
}

export interface CorrectionSummaryView {
  id: string;
  photoId: string;
  statusLabel: string;
  statusTone: Tone;
  topicLabels: string[];
  requestedOn: string;
  marksCount: number;
  suggestionsCount: number;
}

export interface SuggestionView {
  position: number;
  title: string;
  detail: string | null;
  hasLocation: boolean;
}

export interface CorrectionDetailView {
  id: string;
  photoUrl: string | null;
  statusLabel: string;
  statusTone: Tone;
  topicLabels: string[];
  note: string | null;
  requestedOn: string;
  completedOn: string | null;
  /** Student marks and, once delivered, the corrector's suggestion points, each numbered on its own. */
  studentMarkers: MarkerView[];
  suggestionMarkers: MarkerView[];
  suggestions: SuggestionView[];
  crop: CropDto | null;
}

export interface CorrectionAbilities {
  canCancel: boolean;
  canChat: boolean;
  canDeliver: boolean;
}

const formatDate = (value: string, i18n: I18nLike): string =>
  i18n.d ? i18n.d(value, "short") : value;

const statusLabel = (status: CorrectionStatus, i18n: I18nLike): string =>
  i18n.t(`corrections.status.${status}`);

const topicLabel = (topic: Topic, i18n: I18nLike): string => i18n.t(`corrections.topics.${topic}`);

/** Every topic as a selectable chip, label already translated. */
export const topicOptions = (i18n: I18nLike): { id: Topic; label: string }[] =>
  TOPICS.map((topic) => ({ id: topic, label: topicLabel(topic, i18n) }));

export function toCorrectionSummaryView(
  dto: CorrectionSummaryDto,
  i18n: I18nLike,
): CorrectionSummaryView {
  return {
    id: dto.id,
    photoId: dto.photoId,
    statusLabel: statusLabel(dto.status, i18n),
    statusTone: STATUS_TONES[dto.status],
    topicLabels: dto.topics.map((topic) => topicLabel(topic, i18n)),
    requestedOn: formatDate(dto.requestedAt, i18n),
    marksCount: dto.marks,
    suggestionsCount: dto.suggestions,
  };
}

export function toCorrectionDetailView(dto: CorrectionDto, i18n: I18nLike): CorrectionDetailView {
  return {
    id: dto.id,
    photoUrl: dto.photo?.url ?? null,
    statusLabel: statusLabel(dto.status, i18n),
    statusTone: STATUS_TONES[dto.status],
    topicLabels: dto.topics.map((topic) => topicLabel(topic, i18n)),
    note: dto.note,
    requestedOn: formatDate(dto.requestedAt, i18n),
    completedOn: dto.completedAt ? formatDate(dto.completedAt, i18n) : null,
    studentMarkers: dto.marks.map((mark) => ({ label: String(mark.number), x: mark.x, y: mark.y })),
    suggestionMarkers: dto.suggestions.flatMap((suggestion) =>
      suggestion.x === null || suggestion.y === null
        ? []
        : [{ label: String(suggestion.position), x: suggestion.x, y: suggestion.y }],
    ),
    suggestions: dto.suggestions.map((suggestion) => ({
      position: suggestion.position,
      title: suggestion.title,
      detail: suggestion.detail,
      hasLocation: suggestion.x !== null,
    })),
    crop: dto.crop,
  };
}

/** What the signed-in person may do with a correction; the backend checks it again, this only decides what to show. */
export function correctionAbilities(
  dto: CorrectionDto,
  userId: string | null,
): CorrectionAbilities {
  const isStudent = userId !== null && dto.studentId === userId;
  const isCorrector = userId !== null && dto.correctorId === userId;
  const taken = dto.status === "IN_PROGRESS" || dto.status === "COMPLETED";
  return {
    canCancel: isStudent && dto.status === "REQUESTED",
    canChat: taken && (isStudent || isCorrector),
    canDeliver: isCorrector && dto.status === "IN_PROGRESS",
  };
}

export const roundPercent = (value: number): number =>
  Math.round(Math.min(100, Math.max(0, value)) * 10) / 10;

export function toRequestPayload(values: {
  photoId: string;
  topics: Topic[];
  marks: { x: number; y: number }[];
  note: string;
}): RequestCorrectionPayload {
  const note = values.note.trim();
  return {
    photoId: values.photoId,
    topics: values.topics,
    marks: values.marks.slice(0, MAX_MARKS),
    ...(note ? { note } : {}),
  };
}

/** Why the request was refused, as an inline message key; `null` when it is not something the form explains. */
export function requestErrorMessage(error: unknown, i18n: I18nLike): string | null {
  return errorStatus(error) === 402 ? i18n.t("corrections.new.quotaExceeded") : null;
}

export interface DraftSuggestion {
  title: string;
  detail: string;
  x: number | null;
  y: number | null;
}

/** Crop fields stay text while typing; `enabled` false means no crop is sent. */
export interface DraftCrop {
  enabled: boolean;
  x: string;
  y: string;
  width: string;
  height: string;
}

export interface DeliveryErrors {
  suggestions?: string;
  titles?: Record<number, string>;
  crop?: string;
}

export function validateDelivery(
  suggestions: DraftSuggestion[],
  crop: DraftCrop,
  i18n: I18nLike,
): DeliveryErrors {
  const errors: DeliveryErrors = {};
  if (suggestions.length < 1 || suggestions.length > MAX_SUGGESTIONS) {
    errors.suggestions = i18n.t("corrections.deliver.errors.count", { max: MAX_SUGGESTIONS });
  }
  suggestions.forEach((suggestion, index) => {
    const title = suggestion.title.trim();
    if (!title || title.length > MAX_TITLE_LENGTH) {
      (errors.titles ??= {})[index] = i18n.t("corrections.deliver.errors.title", {
        max: MAX_TITLE_LENGTH,
      });
    }
  });
  if (crop.enabled && !parseCrop(crop)) errors.crop = i18n.t("corrections.deliver.errors.crop");
  return errors;
}

/** The crop as numbers, or `null` when a field is not a number or the rectangle leaves the photo. */
function parseCrop(crop: DraftCrop): CropDto | null {
  const [x, y, width, height] = [crop.x, crop.y, crop.width, crop.height].map((field) =>
    field.trim() === "" ? Number.NaN : Number(field),
  );
  if ([x, y, width, height].some((value) => !Number.isFinite(value))) return null;
  if (x! < 0 || y! < 0 || width! <= 0 || height! <= 0 || x! + width! > 100 || y! + height! > 100)
    return null;
  return { x: x!, y: y!, width: width!, height: height! };
}

export function toCompletePayload(
  suggestions: DraftSuggestion[],
  crop: DraftCrop,
): CompleteCorrectionPayload {
  const parsedCrop = crop.enabled ? parseCrop(crop) : null;
  return {
    suggestions: suggestions.map((suggestion) => {
      const detail = suggestion.detail.trim();
      return {
        title: suggestion.title.trim(),
        ...(detail ? { detail } : {}),
        ...(suggestion.x !== null && suggestion.y !== null
          ? { x: suggestion.x, y: suggestion.y }
          : {}),
      };
    }),
    ...(parsedCrop ? { crop: parsedCrop } : {}),
  };
}
