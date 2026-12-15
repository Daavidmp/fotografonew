import { computed, reactive, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { push } from "~/shared/infrastructure/navigation";
import { requestCorrection, type Topic } from "../services/corrections.service";
import {
  MAX_MARKS,
  requestErrorMessage,
  roundPercent,
  toRequestPayload,
  topicOptions,
} from "../transformers/corrections.transformer";

/** The "ask for a correction" form: photo, topics, up to three marks and a note. */
export function useCorrectionRequest() {
  const { t, te } = useI18n({ useScope: "global" });
  const i18n: I18nLike = { t, te };

  const photo = ref<{ id: string; width: number; height: number } | null>(null);
  const values = reactive<{ topics: Topic[]; marks: { x: number; y: number }[]; note: string }>({
    topics: [],
    marks: [],
    note: "",
  });
  const photoMissing = ref(false);

  const topics = computed(() => topicOptions(i18n));

  function setPhoto(uploaded: { id: string; width: number; height: number }): void {
    photo.value = uploaded;
    photoMissing.value = false;
    // Marks belong to a specific picture.
    values.marks = [];
  }

  function toggleTopic(topic: Topic): void {
    const index = values.topics.indexOf(topic);
    if (index === -1) values.topics.push(topic);
    else values.topics.splice(index, 1);
  }

  /** `x`/`y` are percentages; a fourth mark is ignored. */
  function addMark(x: number, y: number): void {
    if (values.marks.length >= MAX_MARKS) return;
    values.marks.push({ x: roundPercent(x), y: roundPercent(y) });
  }

  function removeMark(index: number): void {
    values.marks.splice(index, 1);
  }

  const { error, isLoading, execute } = useAsyncState(async () => {
    const created = await requestCorrection(
      toRequestPayload({
        photoId: photo.value!.id,
        topics: values.topics,
        marks: values.marks,
        note: values.note,
      }),
    );
    await push(`/corrections/${created.id}`);
  });

  /** Set only for a refusal the form explains itself (the monthly quota); other failures reach the toast. */
  const quotaMessage = computed(() =>
    error.value ? requestErrorMessage(error.value, i18n) : null,
  );

  async function submit(): Promise<void> {
    photoMissing.value = photo.value === null;
    if (photoMissing.value) return;
    await execute();
  }

  return {
    photo,
    values,
    topics,
    photoMissing,
    quotaMessage,
    isLoading,
    setPhoto,
    toggleTopic,
    addMark,
    removeMark,
    submit,
  };
}
