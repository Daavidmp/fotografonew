import { computed } from "vue";
import { useRouter } from "vue-router";
import { useAsyncState } from "~/shared/composables/useAsyncState";
import { errorStatus } from "~/shared/transformers/apiError.transformer";
import { fetchConversationByCorrection, openDirectConversation } from "../services/chat.service";

const HTTP_FORBIDDEN = 403;

/** Finds (or opens) the conversation for a correction or a person and goes to it. */
export function useOpenChat() {
  const router = useRouter();

  const { isLoading, error, execute } = useAsyncState(
    async (target: { correctionId?: string; userId?: string }) => {
      const conversation = target.correctionId
        ? await fetchConversationByCorrection(target.correctionId)
        : await openDirectConversation(target.userId ?? "");
      await router.push(`/chat/${conversation.id}`);
      return conversation;
    },
  );

  const isForbidden = computed(() => errorStatus(error.value) === HTTP_FORBIDDEN);

  return { open: execute, isLoading, isForbidden };
}
