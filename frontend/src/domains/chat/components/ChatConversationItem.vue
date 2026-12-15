<script setup lang="ts">
import { RouterLink } from "vue-router";
import UiAvatar from "~/shared/components/display/UiAvatar.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import type { ConversationView } from "../transformers/chat.transformer";

withDefaults(defineProps<{ conversation: ConversationView; active?: boolean }>(), {
  active: false,
});
</script>

<template>
  <li>
    <RouterLink
      :to="`/chat/${conversation.id}`"
      :data-testid="`chat--list--item-${conversation.id}-btn`"
      class="flex items-center gap-3 rounded-card px-3 py-3 transition-colors hover:bg-surface-raised"
      :class="{ 'bg-surface-raised': active }"
    >
      <UiAvatar
        :name="conversation.name"
        :src="conversation.avatarUrl"
        :testid-prefix="`chat--list--item-${conversation.id}-avatar`"
      />
      <div class="flex min-w-0 flex-1 flex-col gap-0.5">
        <div class="flex items-center justify-between gap-2">
          <p
            :data-testid="`chat--list--item-${conversation.id}-name-txt`"
            class="truncate text-sm font-semibold"
          >
            {{ conversation.name }}
          </p>
          <span
            :data-testid="`chat--list--item-${conversation.id}-time-txt`"
            class="shrink-0 text-xs text-text-muted"
            >{{ conversation.time }}</span
          >
        </div>
        <div class="flex items-center justify-between gap-2">
          <p
            :data-testid="`chat--list--item-${conversation.id}-preview-txt`"
            class="truncate text-sm"
            :class="
              conversation.hasUnread ? 'font-medium text-text-primary' : 'text-text-secondary'
            "
          >
            {{ conversation.preview }}
          </p>
          <UiBadge
            v-if="conversation.hasUnread"
            tone="accent"
            :testid-prefix="`chat--list--item-${conversation.id}-unread`"
          >
            <span :aria-label="$t('chat.unreadCount', { count: conversation.unread })">{{
              conversation.unread
            }}</span>
          </UiBadge>
        </div>
        <UiBadge :testid-prefix="`chat--list--item-${conversation.id}-kind`" class="self-start">{{
          conversation.kindLabel
        }}</UiBadge>
      </div>
    </RouterLink>
  </li>
</template>
