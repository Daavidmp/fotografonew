<script setup lang="ts">
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useConversationList } from "../composables/useConversationList";
import ChatConversationItem from "./ChatConversationItem.vue";

withDefaults(defineProps<{ activeId?: string | null }>(), { activeId: null });

const { conversations, isLoading, error, load } = useConversationList();
</script>

<template>
  <FeatureAsyncState
    :is-loading="isLoading && conversations.length === 0"
    :has-error="error !== null"
    :is-empty="conversations.length === 0"
    :empty-title="$t('chat.emptyList')"
    :empty-description="$t('chat.emptyListDescription')"
    testid-prefix="chat--list"
    @retry="load"
  >
    <ul class="flex flex-col gap-1" data-testid="chat--list-table">
      <ChatConversationItem
        v-for="conversation in conversations"
        :key="conversation.id"
        :conversation="conversation"
        :active="conversation.id === activeId"
      />
    </ul>
  </FeatureAsyncState>
</template>
