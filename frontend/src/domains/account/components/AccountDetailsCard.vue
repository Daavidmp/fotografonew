<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import { useAccountDetails } from "../composables/useAccountDetails";

const {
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
} = useAccountDetails();
</script>

<template>
  <UiCard testid-prefix="account--details--card">
    <div class="flex items-start justify-between gap-4">
      <div class="flex items-start gap-3">
        <span
          class="flex size-10 shrink-0 items-center justify-center rounded-xl bg-accent-soft text-accent"
        >
          <UiIcon :name="isUnlocked ? 'lock-open' : 'lock'" :size="20" />
        </span>
        <div class="flex flex-col gap-1">
          <h2 data-testid="account--details--title-txt" class="text-base font-semibold">
            {{ $t("account.details.title") }}
          </h2>
          <p data-testid="account--details--hint-txt" class="text-sm text-text-secondary">
            {{ isUnlocked ? $t("account.details.unlockedHint") : $t("account.details.lockedHint") }}
          </p>
        </div>
      </div>
      <UiButton
        v-if="isUnlocked"
        variant="ghost"
        size="sm"
        testid-prefix="account--details--lock"
        @click="lock"
      >
        <UiIcon name="lock" :size="16" />
        {{ $t("account.details.lock") }}
      </UiButton>
    </div>

    <!-- Locked: one password field. Unlocked: the whole account, editable. -->
    <form
      v-if="!isUnlocked"
      class="mt-5 flex flex-col gap-3 sm:flex-row sm:items-start"
      data-testid="account--details--unlock-form-misc"
      novalidate
      @submit.prevent="unlock"
    >
      <div class="flex flex-1 flex-col gap-1.5">
        <label for="account-unlock-password" class="sr-only">{{
          $t("account.details.password")
        }}</label>
        <UiInput
          id="account-unlock-password"
          v-model="password"
          type="password"
          autocomplete="current-password"
          :placeholder="$t('account.details.password')"
          :invalid="!!unlockError"
          testid-prefix="account--details--unlock-password"
        />
        <p
          v-if="unlockError"
          role="alert"
          data-testid="account--details--unlock-error-txt"
          class="text-sm text-danger"
        >
          {{ unlockError }}
        </p>
      </div>
      <UiButton
        type="submit"
        :loading="isUnlocking"
        :disabled="!password"
        testid-prefix="account--details--unlock"
      >
        <UiIcon name="key-round" :size="18" />
        {{ $t("account.details.unlock") }}
      </UiButton>
    </form>

    <form
      v-else
      class="mt-5 flex flex-col gap-4"
      data-testid="account--details--form-misc"
      novalidate
      @submit.prevent="save"
    >
      <div class="grid gap-4 sm:grid-cols-2">
        <UiField
          :label="$t('account.details.name')"
          for="account-name"
          :error="fieldErrors.displayName ?? null"
          testid-prefix="account--details--name"
        >
          <UiInput
            id="account-name"
            v-model="values.displayName"
            autocomplete="name"
            :invalid="!!fieldErrors.displayName"
            testid-prefix="account--details--name"
          />
        </UiField>
        <UiField
          :label="$t('account.details.email')"
          for="account-email"
          :error="fieldErrors.email ?? null"
          testid-prefix="account--details--email"
        >
          <UiInput
            id="account-email"
            v-model="values.email"
            type="email"
            autocomplete="email"
            :invalid="!!fieldErrors.email"
            testid-prefix="account--details--email"
          />
        </UiField>
      </div>
      <UiField
        :label="$t('account.details.level')"
        for="account-level"
        testid-prefix="account--details--level"
      >
        <UiSelect
          id="account-level"
          v-model="values.experienceLevel"
          :options="levels"
          :placeholder="$t('auth.register.experience')"
          testid-prefix="account--details--level"
        />
      </UiField>

      <fieldset class="flex flex-col gap-3 rounded-control border border-border-subtle p-4">
        <legend class="px-1 text-sm font-medium text-text-secondary">
          {{ $t("account.details.changePassword") }}
        </legend>
        <div class="grid gap-4 sm:grid-cols-2">
          <UiField
            :label="$t('account.details.newPassword')"
            for="account-new-password"
            :error="fieldErrors.newPassword ?? null"
            :hint="$t('account.details.newPasswordHint')"
            testid-prefix="account--details--new-password"
          >
            <UiInput
              id="account-new-password"
              v-model="values.newPassword"
              type="password"
              autocomplete="new-password"
              :invalid="!!fieldErrors.newPassword"
              testid-prefix="account--details--new-password"
            />
          </UiField>
          <UiField
            :label="$t('account.details.repeatPassword')"
            for="account-repeat-password"
            :error="fieldErrors.repeatPassword ?? null"
            testid-prefix="account--details--repeat-password"
          >
            <UiInput
              id="account-repeat-password"
              v-model="values.repeatPassword"
              type="password"
              autocomplete="new-password"
              :invalid="!!fieldErrors.repeatPassword"
              testid-prefix="account--details--repeat-password"
            />
          </UiField>
        </div>
      </fieldset>

      <p
        v-if="saveError"
        role="alert"
        data-testid="account--details--save-error-txt"
        class="text-sm text-danger"
      >
        {{ saveError }}
      </p>
      <p
        v-if="saved"
        role="status"
        data-testid="account--details--saved-txt"
        class="text-sm text-success"
      >
        {{ $t("account.details.saved") }}
      </p>
      <UiButton type="submit" :loading="isSaving" testid-prefix="account--details--save">
        {{ $t("account.details.save") }}
      </UiButton>
    </form>
  </UiCard>
</template>
