<script setup lang="ts">
import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { ChallengeDailyCard } from "~/domains/challenges";
import { CorrectionRecentList } from "~/domains/corrections";
import { LessonContinueList } from "~/domains/lessons";
import { ProgressSummaryCard } from "~/domains/progress";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import DashboardQuickActions from "../components/DashboardQuickActions.vue";
import { greeting, quickActions } from "../transformers/dashboard.transformer";

const { t, te } = useI18n({ useScope: "global" });
const { userInfo, isStaff } = storeToRefs(useAuthenticationStore());

// Derived in computeds so a language switch re-translates; the hour is read once per mount, which is plenty for a greeting.
const hour = new Date().getHours();
const title = computed(() => greeting(hour, userInfo.value?.displayName ?? "", { t, te }));
const actions = computed(() => quickActions(isStaff.value, { t, te }));
</script>

<template>
  <LayoutPage :title="title" :subtitle="$t('dashboard.subtitle')" testid-prefix="dashboard--page">
    <DashboardQuickActions :actions="actions" />

    <div class="grid gap-4 lg:grid-cols-2">
      <ProgressSummaryCard />
      <ChallengeDailyCard />
    </div>

    <section class="flex flex-col gap-3" data-testid="dashboard--page--continue-misc">
      <h2 data-testid="dashboard--page--continue-title-txt" class="text-lg font-semibold">
        {{ $t("dashboard.continueLearning") }}
      </h2>
      <LessonContinueList />
    </section>

    <section class="flex flex-col gap-3" data-testid="dashboard--page--recent-misc">
      <h2 data-testid="dashboard--page--recent-title-txt" class="text-lg font-semibold">
        {{ $t("dashboard.recentCorrections") }}
      </h2>
      <CorrectionRecentList />
    </section>
  </LayoutPage>
</template>
