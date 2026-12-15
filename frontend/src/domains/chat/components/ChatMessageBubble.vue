<script setup lang="ts">
import type { MessageView } from "../transformers/chat.transformer";

defineProps<{ message: MessageView }>();
</script>

<template>
  <li
    class="flex"
    :class="message.mine ? 'justify-end' : 'justify-start'"
    :data-testid="`chat--bubble--${message.id}-misc`"
  >
    <div
      class="flex max-w-[80%] flex-col gap-1 rounded-card px-3 py-2 text-sm"
      :class="message.mine ? 'bg-accent text-on-accent' : 'bg-surface-raised text-text-primary'"
    >
      <img
        v-if="message.photoUrl"
        :src="message.photoUrl"
        :alt="$t('chat.photoAlt')"
        loading="lazy"
        :data-testid="`chat--bubble--${message.id}-photo-misc`"
        class="max-h-72 rounded-control object-contain"
      />
      <p
        v-else-if="message.photoRemoved"
        :data-testid="`chat--bubble--${message.id}-removed-txt`"
        class="italic opacity-80"
      >
        {{ $t("chat.photoRemoved") }}
      </p>
      <p
        v-if="message.text"
        :data-testid="`chat--bubble--${message.id}-text-txt`"
        class="whitespace-pre-wrap break-words"
      >
        {{ message.text }}
      </p>
      <span
        :data-testid="`chat--bubble--${message.id}-time-txt`"
        class="self-end text-xs opacity-70"
        >{{ message.time }}</span
      >
    </div>
  </li>
</template>
