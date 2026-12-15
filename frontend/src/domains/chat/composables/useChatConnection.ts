import { onBeforeUnmount, onMounted } from "vue";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { connectChat, disconnectChat } from "../services/chatConnection.service";
import { useChatStore } from "../stores/chat.store";

/**
 * Keeps the live connection open while the page is mounted. The store does not know the socket: this is where
 * the two meet. The connection is shared and counted, so two pages in a row do not close each other's socket.
 */
export function useChatConnection(): void {
  const store = useChatStore();
  const authentication = useAuthenticationStore();
  const reloadConversations = useAsyncState(() => store.loadConversations());
  const catchUp = useAsyncState(() => store.resync());

  onMounted(() =>
    connectChat({
      onEvent: (event) => {
        if (!store.applyEvent(event)) void reloadConversations.execute();
      },
      onResync: () => void catchUp.execute(),
      accessToken: () => authentication.accessToken,
      refreshSession: () => authentication.refreshToken(),
    }),
  );
  onBeforeUnmount(disconnectChat);
}
