<script setup lang="ts">
import { computed, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import NotificationItem from "../components/NotificationItem.vue";
import { useNotificationsInbox } from "../composables/useNotificationsInbox";

const { t } = useI18n({ useScope: "global" });
const inbox = useNotificationsInbox();

const filterTabs = computed<OptionsCollection>(() => [
  { id: "all", label: t("notifications.filter.all") },
  { id: "unread", label: t("notifications.filter.unread") },
]);
const filter = computed({
  get: () => inbox.filter.value,
  set: (value: string) => {
    inbox.filter.value = value === "unread" ? "unread" : "all";
  },
});

onMounted(inbox.load);
</script>

<template>
  <LayoutPage
    :title="$t('notifications.title')"
    :subtitle="$t('notifications.subtitle')"
    testid-prefix="notifications--page"
  >
    <template #actions>
      <UiButton
        variant="secondary"
        size="sm"
        :disabled="!inbox.canMarkAll.value"
        :loading="inbox.isMarkingAll.value"
        testid-prefix="notifications--page--mark-all"
        @click="inbox.markAll"
      >
        {{ $t("notifications.markAll") }}
      </UiButton>
    </template>

    <FeatureTabs v-model="filter" :tabs="filterTabs" testid-prefix="notifications--page--filter" />

    <FeatureAsyncState
      :is-loading="inbox.isLoading.value"
      :has-error="inbox.hasError.value"
      :is-empty="inbox.views.value.length === 0"
      :empty-title="
        filter === 'unread' ? $t('notifications.emptyUnread') : $t('notifications.empty')
      "
      testid-prefix="notifications--page--state"
      @retry="inbox.load"
    >
      <UiCard :padded="false" testid-prefix="notifications--page--list">
        <ul class="divide-y divide-border-subtle">
          <li
            v-for="item in inbox.views.value"
            :key="item.id"
            :data-testid="`notifications--item-${item.id}-misc`"
          >
            <NotificationItem :notification="item" @open="inbox.open(item)" />
          </li>
        </ul>
        <div
          v-if="inbox.hasMore.value"
          class="flex justify-center border-t border-border-subtle p-3"
        >
          <UiButton
            variant="secondary"
            size="sm"
            :loading="inbox.isLoadingMore.value"
            testid-prefix="notifications--page--more"
            @click="inbox.loadMore"
          >
            {{ $t("generic.actions.loadMore") }}
          </UiButton>
        </div>
      </UiCard>
    </FeatureAsyncState>
  </LayoutPage>
</template>
