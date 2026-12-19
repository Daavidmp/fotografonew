<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import { useAdBanner } from "../composables/useAdBanner";

/**
 * The ad slot of the free plan. There is no ad network yet, so it shows our own ad (go Premium); a real one would
 * render inside this same box. Hidden as soon as the plan is ad-free.
 */
const { showAds } = useAdBanner();
</script>

<template>
  <aside
    v-if="showAds"
    :aria-label="$t('plans.ad.label')"
    data-testid="plans--ad-misc"
    class="mx-4 mt-3 flex flex-col gap-2 rounded-card border border-border-subtle bg-surface-card p-3 sm:flex-row sm:items-center sm:justify-between lg:mx-8"
  >
    <div class="flex min-w-0 flex-col gap-0.5">
      <span
        data-testid="plans--ad--label-txt"
        class="text-[0.65rem] font-semibold uppercase tracking-wide text-text-muted"
      >
        {{ $t("plans.ad.label") }}
      </span>
      <p data-testid="plans--ad--text-txt" class="text-sm text-text-secondary">
        {{ $t("plans.ad.text") }}
      </p>
    </div>
    <UiButton
      to="/plans"
      size="sm"
      class="shrink-0 self-start sm:self-auto"
      testid-prefix="plans--ad--cta"
    >
      {{ $t("plans.ad.cta") }}
    </UiButton>
  </aside>
</template>
