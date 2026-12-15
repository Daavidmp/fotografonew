import { computed, reactive, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { errorStatus } from "~/shared/transformers/apiError.transformer";
import { useAgendaStore } from "../stores/agenda.store";
import {
  agendaErrorMessage,
  emptyProfileForm,
  toProfileForm,
  toProfileRequest,
  validateProfile,
  type ProfileFormValues,
} from "../transformers/agenda.transformer";

const HTTP_NOT_FOUND = 404;

/** The teacher's profile form: loads it (a 404 just means "not created yet"), validates and saves it. */
export function useAgendaProfile() {
  const { t, te } = useI18n({ useScope: "global" });
  const store = useAgendaStore();
  const { profile } = storeToRefs(store);

  const values = reactive<ProfileFormValues>(emptyProfileForm());
  const fieldErrors = ref<Partial<Record<"headline" | "priceEuros" | "sessionMinutes", string>>>(
    {},
  );
  const saved = ref(false);

  watch(profile, (dto) => {
    if (dto) Object.assign(values, toProfileForm(dto));
  });

  const load = useAsyncState(() => store.loadProfile());
  const save = useAsyncState(async () => {
    await store.saveProfile(toProfileRequest(values));
    saved.value = true;
  });

  const hasError = computed(
    () => load.error.value !== null && errorStatus(load.error.value) !== HTTP_NOT_FOUND,
  );
  const saveError = computed(() =>
    save.error.value ? agendaErrorMessage(save.error.value, { t, te }) : null,
  );

  async function submit(): Promise<void> {
    saved.value = false;
    fieldErrors.value = validateProfile(values, { t, te });
    if (Object.keys(fieldErrors.value).length > 0) return;
    await save.execute();
  }

  function toggleTopic(code: string): void {
    values.topics = values.topics.includes(code)
      ? values.topics.filter((topic) => topic !== code)
      : [...values.topics, code];
  }

  return {
    values,
    fieldErrors,
    saved,
    isLoading: load.isLoading,
    hasError,
    load: load.execute,
    isSaving: save.isLoading,
    saveError,
    submit,
    toggleTopic,
  };
}
