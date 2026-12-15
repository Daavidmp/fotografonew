<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import { installState, promptInstall } from "~/shared/infrastructure/installPrompt";
</script>

<template>
  <!-- Nothing to offer once it already runs as the installed app. -->
  <div
    v-if="installState !== 'installed'"
    class="flex flex-col gap-3 rounded-control border border-border-subtle p-4 sm:flex-row sm:items-center"
    data-testid="account--install--box-misc"
  >
    <span
      class="flex size-10 shrink-0 items-center justify-center rounded-xl bg-accent-soft text-accent"
    >
      <UiIcon name="download" :size="20" />
    </span>
    <div class="flex min-w-0 flex-1 flex-col gap-0.5">
      <p data-testid="account--install--title-txt" class="text-sm font-semibold">
        {{ $t("account.install.title") }}
      </p>
      <p data-testid="account--install--hint-txt" class="text-sm text-text-secondary">
        <template v-if="installState === 'manual'">
          {{ $t("account.install.manualBefore") }}
          <UiIcon name="share" :size="14" class="inline align-[-2px]" />
          {{ $t("account.install.manualAfter") }}
        </template>
        <template v-else>{{ $t("account.install.hint") }}</template>
      </p>
    </div>
    <UiButton
      v-if="installState === 'ready'"
      size="sm"
      testid-prefix="account--install--install"
      @click="promptInstall()"
    >
      {{ $t("account.install.action") }}
    </UiButton>
  </div>
</template>
