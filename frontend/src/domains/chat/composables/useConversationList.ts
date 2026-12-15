import { computed, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import { useUserDirectoryStore } from "~/shared/stores/userDirectory";
import { useChatStore } from "../stores/chat.store";
import { toConversationView } from "../transformers/chat.transformer";

/** The list of chats as view models (derived, so a language switch re-translates) and its loading state. */
export function useConversationList() {
  const { t, te, d } = useI18n({ useScope: "global" });
  const store = useChatStore();
  const authentication = useAuthenticationStore();
  const directory = useUserDirectoryStore();

  const { isLoading, error, execute: load } = useAsyncState(() => store.loadConversations());

  const conversations = computed(() =>
    store.conversations.map((dto) =>
      toConversationView(dto, {
        meId: authentication.userInfo?.id ?? null,
        nameOf: (id) => directory.nameOf(id),
        avatarOf: (id) => directory.avatarOf(id),
        i18n: { t, te, d },
      }),
    ),
  );

  onMounted(load);

  return { conversations, isLoading, error, load };
}
