<script setup lang="ts">
import { computed } from "vue";
import { useRoute } from "vue-router";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ChatConversationList from "../components/ChatConversationList.vue";
import ChatThread from "../components/ChatThread.vue";
import { useChatConnection } from "../composables/useChatConnection";

useChatConnection();

const route = useRoute();
const conversationId = computed(() => String(route.params.id));
</script>

<template>
  <LayoutPage :title="$t('chat.title')" back-to="/chat" testid-prefix="chat--thread-page">
    <div class="grid gap-6 lg:grid-cols-[22rem_1fr]">
      <!-- Still mounted on mobile (hidden) so the list is loaded and names are known for the thread. -->
      <div class="hidden lg:block">
        <ChatConversationList :active-id="conversationId" />
      </div>
      <ChatThread :conversation-id="conversationId" />
    </div>
  </LayoutPage>
</template>
