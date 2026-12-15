<script setup lang="ts">
import UiField from "~/shared/components/form/UiField.vue";
import UiInput from "~/shared/components/form/UiInput.vue";
import UiSelect from "~/shared/components/form/UiSelect.vue";

/** Topic, level and free-text search of the catalogue. */
defineProps<{ topics: OptionsCollection; levels: OptionsCollection }>();

const topic = defineModel<string>("topic", { required: true });
const level = defineModel<string>("level", { required: true });
const query = defineModel<string>("query", { required: true });
</script>

<template>
  <div class="grid gap-3 sm:grid-cols-3" data-testid="lessons--filters--form-misc">
    <UiField
      :label="$t('lessons.filters.search')"
      for="lessons-filter-q"
      testid-prefix="lessons--filters--search"
    >
      <UiInput
        id="lessons-filter-q"
        v-model="query"
        type="search"
        :placeholder="$t('lessons.filters.searchPlaceholder')"
        testid-prefix="lessons--filters--search"
      />
    </UiField>
    <UiField
      :label="$t('lessons.filters.topic')"
      for="lessons-filter-topic"
      testid-prefix="lessons--filters--topic-field"
    >
      <UiSelect
        id="lessons-filter-topic"
        v-model="topic"
        :options="topics"
        testid-prefix="lessons--filters--topic"
      />
    </UiField>
    <UiField
      :label="$t('lessons.filters.level')"
      for="lessons-filter-level"
      testid-prefix="lessons--filters--level-field"
    >
      <UiSelect
        id="lessons-filter-level"
        v-model="level"
        :options="levels"
        testid-prefix="lessons--filters--level"
      />
    </UiField>
  </div>
</template>
