<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
</script>

<template>
  <div
    data-testid="lessons--locked--panel-misc"
    class="flex flex-col items-center gap-3 rounded-card border border-warning/40 bg-warning-soft px-6 py-10 text-center"
  >
    <UiIcon name="lock" :size="32" class="text-warning" />
    <h2 data-testid="lessons--locked--title-txt" class="text-lg font-semibold">
      {{ $t("lessons.locked.title") }}
    </h2>
    <p data-testid="lessons--locked--description-txt" class="max-w-md text-sm text-text-secondary">
      {{ $t("lessons.locked.description") }}
    </p>
    <UiButton to="/plans" testid-prefix="lessons--locked--plans">{{
      $t("lessons.locked.cta")
    }}</UiButton>
  </div>
</template>
