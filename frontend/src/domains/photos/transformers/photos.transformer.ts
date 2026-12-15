import { errorStatus } from "~/shared/transformers/apiError.transformer";
import type { PhotoDto } from "../services/photos.service";

export const MAX_PHOTO_BYTES = 25 * 1024 * 1024;
const ACCEPTED_TYPES = ["image/jpeg", "image/png"];

const HTTP_TOO_LARGE = 413;
const HTTP_UNSUPPORTED = 415;

/** What other domains need to know about a photo they just uploaded. */
export interface UploadedPhoto {
  id: string;
  width: number;
  height: number;
  contentType: string;
}

export function toUploadedPhoto(dto: PhotoDto): UploadedPhoto {
  return { id: dto.id, width: dto.width, height: dto.height, contentType: dto.contentType };
}

/** The reason a file cannot be uploaded, checked before spending the upload; `null` when it is fine. */
export function photoFileProblem(
  file: { type: string; size: number },
  i18n: I18nLike,
): string | null {
  if (!ACCEPTED_TYPES.includes(file.type)) return i18n.t("photos.errors.unsupported");
  if (file.size > MAX_PHOTO_BYTES)
    return i18n.t("photos.errors.tooLarge", { max: MAX_PHOTO_BYTES / (1024 * 1024) });
  return null;
}

/** The message for an upload the backend refused (it checks the real content, not the extension). */
export function uploadErrorMessage(error: unknown, i18n: I18nLike): string {
  const status = errorStatus(error);
  if (status === HTTP_UNSUPPORTED) return i18n.t("photos.errors.unsupported");
  if (status === HTTP_TOO_LARGE)
    return i18n.t("photos.errors.tooLarge", { max: MAX_PHOTO_BYTES / (1024 * 1024) });
  return i18n.t("generic.errors.unknown");
}
