<script setup lang="ts">
import { onBeforeUnmount, watch } from "vue";
import { storeToRefs } from "pinia";
import { TOAST_DURATION_MS } from "~/shared/constants/constants";
import { useApplicationStore } from "~/shared/stores/application";

/** Renders the toast queue; the only place toasts are painted. Each one removes itself after a few seconds. */
const application = useApplicationStore();
const { feedbacks } = storeToRefs(application);

const timers = new Map<number, ReturnType<typeof setTimeout>>();

watch(
  feedbacks,
  (queue) => {
    for (const feedback of queue) {
      if (timers.has(feedback.id)) continue;
      timers.set(
        feedback.id,
        setTimeout(() => {
          timers.delete(feedback.id);
          application.removeFeedback(feedback.id);
        }, TOAST_DURATION_MS),
      );
    }
  },
  { deep: true },
);

onBeforeUnmount(() => timers.forEach(clearTimeout));

const TONE: Record<string, string> = {
  ok: "border-success/40 bg-success-soft text-success",
  alert: "border-warning/40 bg-warning-soft text-warning",
  error: "border-danger/40 bg-danger-soft text-danger",
};
</script>

<template>
  <div
    aria-live="polite"
    data-testid="app--feedback--toasts-misc"
    class="pointer-events-none fixed inset-x-0 top-3 z-[60] flex flex-col items-center gap-2 px-3"
  >
    <div
      v-for="feedback in feedbacks"
      :key="feedback.id"
      role="status"
      :data-testid="`app--feedback--toast-${feedback.id}-txt`"
      class="pointer-events-auto w-full max-w-md rounded-control border px-4 py-3 text-sm shadow-lg"
      :class="TONE[feedback.status]"
    >
      {{ $t(feedback.text, feedback.params ?? {}) }}
    </div>
  </div>
</template>
