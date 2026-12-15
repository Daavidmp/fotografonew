<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import AuthFormShell from "../components/AuthFormShell.vue";
import { useAuthForm } from "../composables/useAuthForm";

const { values, fieldErrors, submitError, isLoading, submit } = useAuthForm("login");
</script>

<template>
  <AuthFormShell
    :title="$t('auth.login.title')"
    :subtitle="$t('auth.login.subtitle')"
    :alternative-text="$t('auth.login.noAccount')"
    :alternative-label="$t('auth.login.createAccount')"
    alternative-to="/register"
    testid-prefix="auth--page--login"
  >
    <form class="flex flex-col gap-5" novalidate @submit.prevent="submit">
      <UiField
        for="login-email"
        :label="$t('auth.fields.email')"
        :error="fieldErrors.email"
        testid-prefix="auth--page--login-email"
      >
        <UiInput
          id="login-email"
          v-model="values.email"
          type="email"
          autocomplete="email"
          :invalid="Boolean(fieldErrors.email)"
          testid-prefix="auth--page--login-email"
        />
      </UiField>
      <UiField
        for="login-password"
        :label="$t('auth.fields.password')"
        :error="fieldErrors.password"
        testid-prefix="auth--page--login-password"
      >
        <UiInput
          id="login-password"
          v-model="values.password"
          type="password"
          autocomplete="current-password"
          :invalid="Boolean(fieldErrors.password)"
          testid-prefix="auth--page--login-password"
        />
      </UiField>

      <p
        v-if="submitError"
        role="alert"
        data-testid="auth--page--login-error-txt"
        class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
      >
        {{ submitError }}
      </p>

      <UiButton
        type="submit"
        size="lg"
        block
        :loading="isLoading"
        testid-prefix="auth--page--login-submit"
      >
        {{ $t("auth.login.submit") }}
      </UiButton>
    </form>
  </AuthFormShell>
</template>
