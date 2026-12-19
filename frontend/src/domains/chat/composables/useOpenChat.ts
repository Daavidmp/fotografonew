import { useRouter } from "vue-router";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { fetchConversationByCorrection } from "../services/chat.service";

/** Finds the conversation of a correction and goes to it: the chat only exists to talk about that photo. */
export function useOpenChat() {
  const router = useRouter();

  const { isLoading, execute } = useAsyncState(async (correctionId: string) => {
    const conversation = await fetchConversationByCorrection(correctionId);
    await router.push(`/chat/${conversation.id}`);
    return conversation;
  });

  return { open: execute, isLoading };
}
