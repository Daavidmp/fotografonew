<script setup lang="ts">
import { computed } from "vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import { useThemeSwitch } from "../composables/useThemeSwitch";

const { theme, options, switchTo } = useThemeSwitch();

const selected = computed({
  get: () => theme.value,
  set: (code: string) => switchTo(code),
});
</script>

<template>
  <UiField for="account-theme" :label="$t('account.theme')" testid-prefix="account--page--theme">
    <UiSelect
      id="account-theme"
      icon="settings"
      v-model="selected"
      :options="options"
      testid-prefix="account--page--theme"
    />
  </UiField>
</template>
