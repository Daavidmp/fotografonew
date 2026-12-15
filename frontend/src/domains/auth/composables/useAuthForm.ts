import { computed, reactive, ref } from "vue";
import { useI18n } from "vue-i18n";
import { push } from "~/shared/infrastructure/navigation";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import {
  authErrorMessage,
  validateLogin,
  validateRegister,
  type FieldErrors,
  type RegisterValues,
} from "../transformers/auth.transformer";

type Mode = "login" | "register";

/**
 * Shared behaviour of the login and register forms: values, client-side validation, the submit call and the
 * inline error. The page only renders what this exposes.
 */
export function useAuthForm(mode: Mode) {
  const { t, te } = useI18n({ useScope: "global" });
  const i18n: I18nLike = { t, te };
  const authentication = useAuthenticationStore();

  const values = reactive<RegisterValues>({
    email: "",
    password: "",
    displayName: "",
    experienceLevel: "BEGINNER",
  });
  const fieldErrors = ref<FieldErrors>({});

  const { error, isLoading, execute } = useAsyncState(async () => {
    if (mode === "login") {
      await authentication.login({ email: values.email.trim(), password: values.password });
    } else {
      await authentication.register({
        email: values.email.trim(),
        password: values.password,
        displayName: values.displayName.trim(),
        experienceLevel: values.experienceLevel,
      });
    }
    await push("/");
  });

  const submitError = computed(() => (error.value ? authErrorMessage(error.value, i18n) : null));

  async function submit(): Promise<void> {
    fieldErrors.value =
      mode === "login" ? validateLogin(values, i18n) : validateRegister(values, i18n);
    if (Object.keys(fieldErrors.value).length > 0) return;
    await execute();
  }

  return { values, fieldErrors, submitError, isLoading, submit };
}
