import { computed, type Ref } from "vue";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useChatStore } from "../stores/chat.store";

/** The pagination cursor of a thread: whether older messages may exist and the call that loads the next page. */
export function useOlderMessages(conversationId: Ref<string>) {
  const store = useChatStore();
  const hasOlder = computed(() => store.hasOlder[conversationId.value] ?? false);
  const { isLoading, execute } = useAsyncState((id: string) => store.loadOlder(id));

  return { hasOlder, isLoadingOlder: isLoading, loadOlder: () => execute(conversationId.value) };
}
