import { computed, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { push } from "~/shared/infrastructure/navigation";
import { useNotificationsStore } from "../stores/notifications.store";
import {
  toNotificationView,
  type NotificationView,
} from "../transformers/notifications.transformer";

export type InboxFilter = "all" | "unread";

/** The inbox page's behaviour: the filter, the paged list, opening one (marks it read, then navigates) and mark all. */
export function useNotificationsInbox() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useNotificationsStore();
  const { items, hasMore, unreadCount } = storeToRefs(store);

  const filter = ref<InboxFilter>("all");

  const first = useAsyncState(() => store.load(filter.value === "unread"));
  const more = useAsyncState(() => store.loadMore());
  const marking = useAsyncState(() => store.markAllRead());
  const reading = useAsyncState((id: string) => store.markRead(id));

  const views = computed(() => items.value.map((item) => toNotificationView(item, { t, te, d })));
  // The counter is loaded by the bell, which may not have answered yet on a direct visit: an unread one on screen is
  // reason enough to offer "mark all".
  const canMarkAll = computed(
    () => unreadCount.value > 0 || items.value.some((item) => !item.read),
  );

  watch(filter, () => void first.execute());

  /** A failed "mark as read" must not trap the person: the navigation happens anyway. */
  async function open(view: NotificationView): Promise<void> {
    if (!view.read) await reading.execute(view.id);
    if (view.target) await push(view.target);
  }

  return {
    filter,
    views,
    hasMore,
    canMarkAll,
    isLoading: first.isLoading,
    isLoadingMore: more.isLoading,
    isMarkingAll: marking.isLoading,
    hasError: computed(() => first.error.value !== null || more.error.value !== null),
    load: first.execute,
    loadMore: more.execute,
    markAll: marking.execute,
    open,
  };
}
