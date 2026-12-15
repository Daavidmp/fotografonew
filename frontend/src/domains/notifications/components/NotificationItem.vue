<script setup lang="ts">
import type { NotificationView } from "../transformers/notifications.transformer";

defineProps<{ notification: NotificationView }>();
defineEmits<{ open: [] }>();
</script>

<template>
  <button
    type="button"
    :data-testid="`notifications--item-${notification.id}-btn`"
    class="flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-surface-raised"
    @click="$emit('open')"
  >
    <span
      v-if="!notification.read"
      :data-testid="`notifications--item-${notification.id}-unread-misc`"
      :title="$t('notifications.unreadMark')"
      class="mt-1.5 size-2 shrink-0 rounded-full bg-accent"
    />
    <span v-else class="mt-1.5 size-2 shrink-0" />
    <span class="flex min-w-0 flex-1 flex-col gap-0.5">
      <span
        :data-testid="`notifications--item-${notification.id}-title-txt`"
        class="text-sm"
        :class="notification.read ? 'text-text-secondary' : 'font-semibold'"
      >
        {{ notification.title }}
      </span>
      <span
        :data-testid="`notifications--item-${notification.id}-body-txt`"
        class="text-sm text-text-secondary"
        >{{ notification.body }}</span
      >
      <span
        :data-testid="`notifications--item-${notification.id}-date-txt`"
        class="text-xs text-text-muted"
        >{{ notification.dateLabel }}</span
      >
    </span>
  </button>
</template>
