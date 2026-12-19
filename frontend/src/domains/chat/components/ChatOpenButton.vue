<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import { useOpenChat } from "../composables/useOpenChat";

/** Opens the chat of a correction and goes to it. */
const props = withDefaults(
  defineProps<{ correctionId: string; label?: string; testidPrefix?: string }>(),
  {
    label: undefined,
    testidPrefix: "chat--open",
  },
);

const { open, isLoading } = useOpenChat();
</script>

<template>
  <UiButton
    variant="secondary"
    :loading="isLoading"
    :testid-prefix="props.testidPrefix"
    @click="open(props.correctionId)"
  >
    <UiIcon name="message-circle" :size="18" />
    {{ label ?? $t("chat.open.label") }}
  </UiButton>
</template>
