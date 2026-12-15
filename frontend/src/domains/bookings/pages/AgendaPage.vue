<script setup lang="ts">
import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import AgendaBookingsPanel from "../components/AgendaBookingsPanel.vue";
import AgendaProfileForm from "../components/AgendaProfileForm.vue";
import AgendaSlotsPanel from "../components/AgendaSlotsPanel.vue";

const { t } = useI18n({ useScope: "global" });

const tab = ref("profile");
const tabs = computed<OptionsCollection>(() => [
  { id: "profile", label: t("bookings.agenda.tabs.profile") },
  { id: "slots", label: t("bookings.agenda.tabs.slots") },
  { id: "bookings", label: t("bookings.agenda.tabs.bookings") },
]);
</script>

<template>
  <LayoutPage
    :title="$t('bookings.agenda.title')"
    :subtitle="$t('bookings.agenda.subtitle')"
    testid-prefix="agenda--page"
  >
    <FeatureTabs v-model="tab" :tabs="tabs" testid-prefix="agenda--page--tabs" />
    <AgendaProfileForm v-if="tab === 'profile'" />
    <AgendaSlotsPanel v-else-if="tab === 'slots'" />
    <AgendaBookingsPanel v-else />
  </LayoutPage>
</template>
