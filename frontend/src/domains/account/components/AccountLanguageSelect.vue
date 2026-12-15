<script setup lang="ts">
import { computed } from "vue";
import UiField from "~/shared/components/form/UiField.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";
import { useLanguageSwitch } from "../composables/useLanguageSwitch";

const { locale, options, switchTo } = useLanguageSwitch();

// `v-model` writes go through the switch, which loads the messages before the locale changes.
const selected = computed({
  get: () => locale.value,
  set: (code: string) => void switchTo(code),
});
</script>

<template>
  <UiField
    for="account-language"
    :label="$t('account.language')"
    testid-prefix="account--page--language"
  >
    <UiSelect
      id="account-language"
      icon="globe"
      v-model="selected"
      :options="options"
      testid-prefix="account--page--language"
    />
  </UiField>
</template>
