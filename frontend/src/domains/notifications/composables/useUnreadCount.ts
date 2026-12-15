import { computed, onBeforeUnmount, onMounted } from "vue";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useNotificationsStore } from "../stores/notifications.store";
import { unreadCountLabel } from "../transformers/notifications.transformer";

const REFRESH_MS = 60_000;

/** The unread counter, refreshed every minute while the tab is visible and again when the person comes back to it. */
export function useUnreadCount() {
  const store = useNotificationsStore();
  const { unreadCount } = storeToRefs(store);
  const { execute: refresh } = useAsyncState(() => store.loadUnreadCount());

  let timer: ReturnType<typeof setInterval> | undefined;

  function refreshIfVisible(): void {
    if (!document.hidden) void refresh();
  }

  onMounted(() => {
    void refresh();
    timer = setInterval(refreshIfVisible, REFRESH_MS);
    document.addEventListener("visibilitychange", refreshIfVisible);
  });

  onBeforeUnmount(() => {
    clearInterval(timer);
    document.removeEventListener("visibilitychange", refreshIfVisible);
  });

  return { count: unreadCount, label: computed(() => unreadCountLabel(unreadCount.value)) };
}
