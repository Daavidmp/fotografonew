import { computed, reactive, ref, type Ref } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { useUserDirectoryStore } from "~/shared/stores/userDirectory";
import {
  cancelCorrection,
  completeCorrection,
  fetchCorrection,
} from "../services/corrections.service";
import {
  correctionAbilities,
  MAX_SUGGESTIONS,
  roundPercent,
  toCompletePayload,
  toCorrectionDetailView,
  validateDelivery,
  type DeliveryErrors,
  type DraftCrop,
  type DraftSuggestion,
} from "../transformers/corrections.transformer";

const emptySuggestion = (): DraftSuggestion => ({ title: "", detail: "", x: null, y: null });

/** One correction: load it, cancel it (student) or deliver it (assigned corrector). */
export function useCorrectionDetail(id: Ref<string>) {
  const { t, te, d } = useI18n({ useScope: "global" });
  const i18n: I18nLike = { t, te, d };
  const authentication = useAuthenticationStore();
  const directory = useUserDirectoryStore();

  const load = useAsyncState(async () => {
    const dto = await fetchCorrection(id.value);
    await directory.ensure([dto.studentId, ...(dto.correctorId ? [dto.correctorId] : [])]);
    return dto;
  });

  const view = computed(() =>
    load.data.value ? toCorrectionDetailView(load.data.value, i18n) : null,
  );
  const abilities = computed(() =>
    load.data.value
      ? correctionAbilities(load.data.value, authentication.userInfo?.id ?? null)
      : { canCancel: false, canChat: false, canDeliver: false },
  );
  const studentName = computed(() =>
    load.data.value ? directory.nameOf(load.data.value.studentId) : "",
  );
  const correctorName = computed(() =>
    load.data.value?.correctorId ? directory.nameOf(load.data.value.correctorId) : "",
  );
  /** The other party for the chat button, from the viewer's point of view. */
  const peerId = computed(() => {
    const dto = load.data.value;
    if (!dto) return null;
    return dto.studentId === authentication.userInfo?.id ? dto.correctorId : dto.studentId;
  });

  const cancel = useAsyncState(async () => {
    await cancelCorrection(id.value);
    await load.execute();
  });

  // ── Delivery form ──
  const suggestions = ref<DraftSuggestion[]>([emptySuggestion()]);
  const crop = reactive<DraftCrop>({ enabled: false, x: "", y: "", width: "", height: "" });
  const deliveryErrors = ref<DeliveryErrors>({});
  /** The suggestion that the next tap on the photo will place; `null` when none is being placed. */
  const placingIndex = ref<number | null>(null);

  function addSuggestion(): void {
    if (suggestions.value.length < MAX_SUGGESTIONS) suggestions.value.push(emptySuggestion());
  }

  function removeSuggestion(index: number): void {
    suggestions.value.splice(index, 1);
    placingIndex.value = null;
  }

  function placeOnPhoto(x: number, y: number): void {
    const target = placingIndex.value === null ? undefined : suggestions.value[placingIndex.value];
    if (!target) return;
    target.x = roundPercent(x);
    target.y = roundPercent(y);
    placingIndex.value = null;
  }

  function clearLocation(index: number): void {
    const target = suggestions.value[index];
    if (target) {
      target.x = null;
      target.y = null;
    }
  }

  const deliver = useAsyncState(async () => {
    await completeCorrection(id.value, toCompletePayload(suggestions.value, crop));
    await load.execute();
  });

  async function submitDelivery(): Promise<void> {
    deliveryErrors.value = validateDelivery(suggestions.value, crop, i18n);
    if (Object.keys(deliveryErrors.value).length > 0) return;
    await deliver.execute();
  }

  /** Markers drawn while the corrector composes: the student's marks plus the points already placed. */
  const draftMarkers = computed(() =>
    suggestions.value.flatMap((suggestion, index) =>
      suggestion.x === null || suggestion.y === null
        ? []
        : [{ label: String(index + 1), x: suggestion.x, y: suggestion.y }],
    ),
  );

  return {
    view,
    abilities,
    studentName,
    correctorName,
    peerId,
    isLoading: load.isLoading,
    hasError: computed(() => load.error.value !== null),
    load: load.execute,
    cancel: cancel.execute,
    isCancelling: cancel.isLoading,
    suggestions,
    crop,
    deliveryErrors,
    placingIndex,
    draftMarkers,
    isDelivering: deliver.isLoading,
    addSuggestion,
    removeSuggestion,
    placeOnPhoto,
    clearLocation,
    submitDelivery,
  };
}
