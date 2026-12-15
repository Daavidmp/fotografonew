import { ref } from "vue";
import { defineStore } from "pinia";
import type { FeedbackPayload } from "~/shared/infrastructure/feedback";

export interface QueuedFeedback extends FeedbackPayload {
  id: number;
}

/** App-wide UI state that survives a route change: the toast queue. */
export const useApplicationStore = defineStore("application", () => {
  // ── State ──
  const feedbacks = ref<QueuedFeedback[]>([]);
  let nextId = 0;

  // ── Actions ──
  function addFeedback(payload: FeedbackPayload): number {
    const id = nextId++;
    feedbacks.value.push({ ...payload, id });
    return id;
  }

  function removeFeedback(id: number): void {
    feedbacks.value = feedbacks.value.filter((feedback) => feedback.id !== id);
  }

  return { feedbacks, addFeedback, removeFeedback };
});
