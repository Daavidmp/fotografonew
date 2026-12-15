import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { uploadPhoto } from "../services/photos.service";
import {
  photoFileProblem,
  toUploadedPhoto,
  uploadErrorMessage,
  type UploadedPhoto,
} from "../transformers/photos.transformer";

/** Validates a chosen file, uploads it and exposes the loading flag and the inline error. */
export function usePhotoUpload() {
  const { t, te } = useI18n({ useScope: "global" });
  const i18n: I18nLike = { t, te };

  const fileProblem = ref<string | null>(null);

  const { error, isLoading, execute } = useAsyncState(async (file: File) =>
    toUploadedPhoto(await uploadPhoto(file)),
  );

  const errorMessage = computed(
    () => fileProblem.value ?? (error.value ? uploadErrorMessage(error.value, i18n) : null),
  );

  /** Resolves to the uploaded photo, or `undefined` when the file was refused (see `errorMessage`). */
  async function upload(file: File): Promise<UploadedPhoto | undefined> {
    fileProblem.value = photoFileProblem(file, i18n);
    if (fileProblem.value) return undefined;
    return execute(file);
  }

  return { upload, isLoading, errorMessage };
}
