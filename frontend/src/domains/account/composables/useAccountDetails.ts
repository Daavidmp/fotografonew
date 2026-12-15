import { computed, onBeforeUnmount, reactive, ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { errorDetail, errorStatus } from "~/shared/transformers/apiError.transformer";
import { updateAccount, verifyPassword } from "../services/account.service";
import {
  accountFormFrom,
  levelOptions,
  toAccountUpdate,
  validateAccountForm,
  type AccountFormErrors,
  type AccountFormValues,
} from "../transformers/account.transformer";

const HTTP_FORBIDDEN = 403;
const HTTP_CONFLICT = 409;

/**
 * The account details behind the password: locked until the user types it, then an edit form that saves with it.
 * The password stays only in this closure while unlocked and is dropped on lock or when the page goes away.
 */
export function useAccountDetails() {
  const { t, te } = useI18n({ useScope: "global" });
  const authentication = useAuthenticationStore();
  const { userInfo } = storeToRefs(authentication);

  const isUnlocked = ref(false);
  const password = ref("");
  const unlockError = ref<string | null>(null);
  const isUnlocking = ref(false);

  const values = reactive<AccountFormValues>({
    displayName: "",
    email: "",
    experienceLevel: "",
    newPassword: "",
    repeatPassword: "",
  });
  const fieldErrors = ref<AccountFormErrors>({});
  const saveError = ref<string | null>(null);
  const isSaving = ref(false);
  const saved = ref(false);
  const levels = computed(() => levelOptions({ t, te }));

  let verified = "";

  function resetForm(): void {
    if (userInfo.value) Object.assign(values, accountFormFrom(userInfo.value));
    fieldErrors.value = {};
    saveError.value = null;
  }

  async function unlock(): Promise<void> {
    if (!password.value || isUnlocking.value) return;
    isUnlocking.value = true;
    unlockError.value = null;
    try {
      await verifyPassword(password.value);
      verified = password.value;
      isUnlocked.value = true;
      saved.value = false;
      resetForm();
    } catch (error) {
      unlockError.value =
        errorStatus(error) === HTTP_FORBIDDEN
          ? t("account.details.errors.wrongPassword")
          : (errorDetail(error) ?? t("generic.errors.unknown"));
    } finally {
      password.value = "";
      isUnlocking.value = false;
    }
  }

  function lock(): void {
    verified = "";
    isUnlocked.value = false;
    password.value = "";
    unlockError.value = null;
    resetForm();
  }

  async function save(): Promise<void> {
    const user = userInfo.value;
    if (!user || isSaving.value) return;
    saved.value = false;
    saveError.value = null;
    fieldErrors.value = validateAccountForm(values, { t, te });
    if (Object.keys(fieldErrors.value).length) return;
    const payload = toAccountUpdate(values, user, verified);
    if (!payload) {
      saveError.value = t("account.details.nothingChanged");
      return;
    }
    isSaving.value = true;
    try {
      authentication.userInfo = await updateAccount(payload);
      if (payload.newPassword) verified = payload.newPassword;
      resetForm();
      saved.value = true;
    } catch (error) {
      const status = errorStatus(error);
      if (status === HTTP_FORBIDDEN) {
        // The password changed somewhere else since it was typed: ask for it again.
        lock();
        unlockError.value = t("account.details.errors.wrongPassword");
      } else if (status === HTTP_CONFLICT) {
        fieldErrors.value = { email: t("auth.errors.emailTaken") };
      } else {
        saveError.value = errorDetail(error) ?? t("generic.errors.unknown");
      }
    } finally {
      isSaving.value = false;
    }
  }

  onBeforeUnmount(lock);

  return {
    isUnlocked,
    password,
    unlockError,
    isUnlocking,
    unlock,
    lock,
    values,
    fieldErrors,
    saveError,
    isSaving,
    saved,
    levels,
    save,
  };
}
