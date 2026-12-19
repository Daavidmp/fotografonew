<script setup lang="ts">
import UiIcon from "~/shared/components/display/UiIcon.vue";

/** The hours the teachers correct photos: a request sent outside them is picked up when they start again. */
const props = withDefaults(defineProps<{ forStaff?: boolean; testidPrefix: string }>(), {
  forStaff: false,
});
</script>

<template>
  <p
    :data-testid="`${props.testidPrefix}-txt`"
    class="flex items-start gap-2 rounded-control bg-accent-soft px-3 py-2 text-sm text-text-primary"
  >
    <UiIcon name="clock" :size="18" class="mt-0.5 shrink-0 text-accent" />
    {{ props.forStaff ? $t("corrections.hours.staff") : $t("corrections.hours.student") }}
  </p>
</template>
