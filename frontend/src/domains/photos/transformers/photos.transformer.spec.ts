// @vitest-environment node
import { describe, expect, it } from "vitest";
import {
  MAX_PHOTO_BYTES,
  photoFileProblem,
  toUploadedPhoto,
  uploadErrorMessage,
} from "./photos.transformer";

const i18n: I18nLike = {
  t: (key, named) => (named ? `${key}:${JSON.stringify(named)}` : key),
  te: () => true,
};

describe("photos.transformer", () => {
  it("should keep only what other domains need of an uploaded photo", () => {
    expect(
      toUploadedPhoto({
        id: "p1",
        contentType: "image/png",
        sizeBytes: 10,
        width: 100,
        height: 50,
        createdAt: "2026-12-15T10:00:00Z",
      }),
    ).toEqual({ id: "p1", width: 100, height: 50, contentType: "image/png" });
  });

  it.each(["image/jpeg", "image/png"])("should accept %s up to the size limit", (type) => {
    expect(photoFileProblem({ type, size: MAX_PHOTO_BYTES }, i18n)).toBeNull();
  });

  it("should refuse anything that is not JPEG or PNG (HEIC from an iPhone must be converted first)", () => {
    expect(photoFileProblem({ type: "image/heic", size: 10 }, i18n)).toBe(
      "photos.errors.unsupported",
    );
    expect(photoFileProblem({ type: "", size: 10 }, i18n)).toBe("photos.errors.unsupported");
  });

  it("should refuse a file over 25 MB, saying the limit", () => {
    expect(photoFileProblem({ type: "image/png", size: MAX_PHOTO_BYTES + 1 }, i18n)).toBe(
      'photos.errors.tooLarge:{"max":25}',
    );
  });

  it("should translate the backend's refusals by status", () => {
    expect(uploadErrorMessage({ response: { status: 415 } }, i18n)).toBe(
      "photos.errors.unsupported",
    );
    expect(uploadErrorMessage({ response: { status: 413 } }, i18n)).toBe(
      'photos.errors.tooLarge:{"max":25}',
    );
    expect(uploadErrorMessage({ response: { status: 500 } }, i18n)).toBe("generic.errors.unknown");
  });
});
