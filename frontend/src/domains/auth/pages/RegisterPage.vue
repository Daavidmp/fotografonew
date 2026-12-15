<script setup lang="ts">
import { computed } from "vue";
import { useI18n } from "vue-i18n";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import AuthFormShell from "../components/AuthFormShell.vue";
import { useAuthForm } from "../composables/useAuthForm";
import { experienceOptions } from "../transformers/auth.transformer";

const { t, te } = useI18n({ useScope: "global" });
const { values, fieldErrors, submitError, isLoading, submit } = useAuthForm("register");

const experiences = computed(() => experienceOptions({ t, te }));
</script>

<template>
  <AuthFormShell
    :title="$t('auth.register.title')"
    :subtitle="$t('auth.register.subtitle')"
    :alternative-text="$t('auth.register.haveAccount')"
    :alternative-label="$t('auth.register.signIn')"
    alternative-to="/login"
    testid-prefix="auth--page--register"
  >
    <form class="flex flex-col gap-5" novalidate @submit.prevent="submit">
      <UiField
        for="register-name"
        :label="$t('auth.fields.displayName')"
        :error="fieldErrors.displayName"
        testid-prefix="auth--page--register-name"
      >
        <UiInput
          id="register-name"
          v-model="values.displayName"
          autocomplete="name"
          :invalid="Boolean(fieldErrors.displayName)"
          testid-prefix="auth--page--register-name"
        />
      </UiField>
      <UiField
        for="register-email"
        :label="$t('auth.fields.email')"
        :error="fieldErrors.email"
        testid-prefix="auth--page--register-email"
      >
        <UiInput
          id="register-email"
          v-model="values.email"
          type="email"
          autocomplete="email"
          :invalid="Boolean(fieldErrors.email)"
          testid-prefix="auth--page--register-email"
        />
      </UiField>
      <UiField
        for="register-password"
        :label="$t('auth.fields.password')"
        :error="fieldErrors.password"
        :hint="$t('auth.fields.passwordHint')"
        testid-prefix="auth--page--register-password"
      >
        <UiInput
          id="register-password"
          v-model="values.password"
          type="password"
          autocomplete="new-password"
          :invalid="Boolean(fieldErrors.password)"
          testid-prefix="auth--page--register-password"
        />
      </UiField>
      <UiField
        for="register-level"
        :label="$t('auth.fields.experience')"
        testid-prefix="auth--page--register-level"
      >
        <UiSelect
          id="register-level"
          v-model="values.experienceLevel"
          :options="experiences"
          testid-prefix="auth--page--register-level"
        />
      </UiField>

      <p
        v-if="submitError"
        role="alert"
        data-testid="auth--page--register-error-txt"
        class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
      >
        {{ submitError }}
      </p>

      <UiButton
        type="submit"
        size="lg"
        block
        :loading="isLoading"
        testid-prefix="auth--page--register-submit"
      >
        {{ $t("auth.register.submit") }}
      </UiButton>
    </form>
  </AuthFormShell>
</template>
