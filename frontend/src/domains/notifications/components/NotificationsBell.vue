<script setup lang="ts">
import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { RouterLink } from "vue-router";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import { useUnreadCount } from "../composables/useUnreadCount";

/** Bell with the unread counter; it keeps itself fresh and links to the inbox. */
const { t } = useI18n({ useScope: "global" });
const { count, label } = useUnreadCount();

const accessibleName = computed(() =>
  count.value > 0 ? t("notifications.bellUnread", { count: count.value }) : t("notifications.bell"),
);
</script>

<template>
  <RouterLink
    to="/notifications"
    :aria-label="accessibleName"
    :title="accessibleName"
    data-testid="notifications--bell-btn"
    class="relative inline-flex size-10 items-center justify-center rounded-full text-text-secondary transition-colors hover:bg-surface-raised hover:text-text-primary"
  >
    <UiIcon name="bell" />
    <span
      v-if="label"
      data-testid="notifications--bell-count-txt"
      class="absolute -right-0.5 -top-0.5 flex min-w-5 items-center justify-center rounded-full bg-accent px-1 text-[0.65rem] font-semibold leading-5 text-on-accent"
    >
      {{ label }}
    </span>
  </RouterLink>
</template>
