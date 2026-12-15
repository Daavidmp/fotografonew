<script setup lang="ts">
import UiEmptyState from "~/shared/components/feedback/UiEmptyState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ChatConversationList from "../components/ChatConversationList.vue";
import { useChatConnection } from "../composables/useChatConnection";

useChatConnection();
</script>

<template>
  <LayoutPage :title="$t('chat.title')" testid-prefix="chat--page">
    <div class="grid grid-cols-1 gap-6 lg:grid-cols-[22rem_minmax(0,1fr)]">
      <ChatConversationList />
      <div class="hidden lg:block">
        <UiEmptyState
          icon="message-circle"
          :title="$t('chat.selectConversation')"
          testid-prefix="chat--page--select"
        />
      </div>
    </div>
  </LayoutPage>
</template>
