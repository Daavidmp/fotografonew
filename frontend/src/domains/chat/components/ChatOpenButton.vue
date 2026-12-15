<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import { useOpenChat } from "../composables/useOpenChat";

/** Opens the chat of a correction (`correctionId`) or a direct chat with a person (`userId`) and goes to it. */
const props = withDefaults(
  defineProps<{ correctionId?: string; userId?: string; label?: string; testidPrefix?: string }>(),
  {
    correctionId: undefined,
    userId: undefined,
    label: undefined,
    testidPrefix: "chat--open",
  },
);

const { open, isLoading, isForbidden } = useOpenChat();
</script>

<template>
  <div class="flex flex-col gap-2" :data-testid="`${props.testidPrefix}-misc`">
    <UiButton
      variant="secondary"
      :loading="isLoading"
      :testid-prefix="props.testidPrefix"
      @click="open({ correctionId: props.correctionId, userId: props.userId })"
    >
      <UiIcon name="message-circle" :size="18" />
      {{ label ?? $t("chat.open.label") }}
    </UiButton>
    <p
      v-if="isForbidden"
      role="alert"
      :data-testid="`${props.testidPrefix}--forbidden-txt`"
      class="text-sm text-danger"
    >
      {{ $t("chat.open.forbidden") }}
    </p>
  </div>
</template>
