<script setup lang="ts">
import { computed } from "vue";
import { useRoute } from "vue-router";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import ChatThread from "../components/ChatThread.vue";
import { useChatConnection } from "../composables/useChatConnection";

useChatConnection();

const route = useRoute();
const conversationId = computed(() => String(route.params.id));
</script>

<template>
  <LayoutPage :title="$t('chat.title')" back-to="/corrections" testid-prefix="chat--thread-page">
    <p data-testid="chat--thread-page--hint-txt" class="text-sm text-text-secondary">
      {{ $t("chat.hint") }}
    </p>
    <ChatThread :conversation-id="conversationId" />
  </LayoutPage>
</template>
