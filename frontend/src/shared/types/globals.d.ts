/**
 * Domain-agnostic kernel vocabulary, ambient on purpose (no import needed where it is used).
 * A domain DTO never goes here.
 */

/** The slice of vue-i18n that pure modules (transformers) receive as a parameter. */
interface I18nLike {
  t: (key: string, named?: Record<string, unknown>, choice?: number) => string;
  te: (key: string) => boolean;
  /** Optional: a date goes through a named datetime format registered in `~/shared/i18n`. */
  d?: (value: Date | number | string, format?: string) => string;
}

/** `{ id, label }` pairs a select renders; the label is already translated. */
type OptionsCollection = Array<{ id: string; label: string }>;
