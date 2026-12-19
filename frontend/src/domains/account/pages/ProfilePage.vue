<script setup lang="ts">
import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { storeToRefs } from "pinia";
import { LessonMyCourses } from "~/domains/lessons";
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiAvatar from "~/shared/components/display/UiAvatar.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import FeatureTabs from "~/shared/components/layout/FeatureTabs.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import AccountDetailsCard from "../components/AccountDetailsCard.vue";
import AccountInstallApp from "../components/AccountInstallApp.vue";
import AccountLanguageSelect from "../components/AccountLanguageSelect.vue";
import AccountThemeSelect from "../components/AccountThemeSelect.vue";
import { toProfileView } from "../transformers/account.transformer";

const { t, te, d } = useI18n({ useScope: "global" });
const authentication = useAuthenticationStore();
const { userInfo } = storeToRefs(authentication);

// Derived in a computed from the raw user so a language switch re-translates it.
const profile = computed(() =>
  userInfo.value ? toProfileView(userInfo.value, { t, te, d }) : null,
);

const tab = ref("profile");
const tabs = computed(() => [
  { id: "profile", label: t("account.tabs.profile") },
  { id: "courses", label: t("account.tabs.courses") },
]);
</script>

<template>
  <LayoutPage :title="$t('account.title')" testid-prefix="account--page">
    <FeatureTabs v-model="tab" :tabs="tabs" testid-prefix="account--page--tabs" />

    <LessonMyCourses v-if="tab === 'courses'" />

    <template v-else>
      <UiCard v-if="profile" testid-prefix="account--page--identity">
        <div class="flex items-center gap-4">
          <UiAvatar
            :name="profile.displayName"
            :src="profile.avatarUrl"
            :size="64"
            testid-prefix="account--page--avatar"
          />
          <div class="flex min-w-0 flex-col gap-1">
            <p data-testid="account--page--name-txt" class="truncate text-lg font-semibold">
              {{ profile.displayName }}
            </p>
            <p data-testid="account--page--email-txt" class="truncate text-sm text-text-secondary">
              {{ profile.email }}
            </p>
            <div class="flex flex-wrap gap-2 pt-1">
              <UiBadge
                v-for="role in profile.roleLabels"
                :key="role"
                tone="accent"
                testid-prefix="account--page--role"
                >{{ role }}</UiBadge
              >
              <UiBadge v-if="profile.experienceLabel" testid-prefix="account--page--experience">{{
                profile.experienceLabel
              }}</UiBadge>
            </div>
          </div>
        </div>
        <p data-testid="account--page--since-txt" class="mt-4 text-xs text-text-muted">
          {{ $t("account.memberSince", { date: profile.memberSince }) }}
        </p>
      </UiCard>

      <AccountDetailsCard v-if="profile" />

      <UiCard testid-prefix="account--page--settings">
        <h2 data-testid="account--page--settings-title-txt" class="mb-4 text-base font-semibold">
          {{ $t("account.settings") }}
        </h2>
        <div class="flex flex-col gap-4">
          <AccountLanguageSelect />
          <AccountThemeSelect />
          <AccountInstallApp />
        </div>
      </UiCard>

      <UiButton
        variant="danger"
        testid-prefix="account--page--logout"
        @click="authentication.logout()"
      >
        <UiIcon name="log-out" :size="18" />
        {{ $t("account.logout") }}
      </UiButton>
    </template>
  </LayoutPage>
</template>
