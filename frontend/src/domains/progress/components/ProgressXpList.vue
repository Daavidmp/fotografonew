<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import type { XpEntryView } from "../transformers/progress.transformer";

defineProps<{ entries: XpEntryView[]; hasMore: boolean; isLoadingMore: boolean }>();
defineEmits<{ loadMore: [] }>();
</script>

<template>
  <UiCard testid-prefix="progress--xp-list" :padded="false">
    <ul class="divide-y divide-border-subtle">
      <li
        v-for="entry in entries"
        :key="entry.id"
        :data-testid="`progress--xp-entry-${entry.id}-misc`"
        class="flex items-center justify-between gap-3 px-4 py-3"
      >
        <div class="min-w-0">
          <p :data-testid="`progress--xp-entry-${entry.id}-source-txt`" class="text-sm font-medium">
            {{ entry.sourceLabel }}
          </p>
          <p
            :data-testid="`progress--xp-entry-${entry.id}-date-txt`"
            class="text-xs text-text-muted"
          >
            {{ entry.dateLabel }}
          </p>
        </div>
        <p
          :data-testid="`progress--xp-entry-${entry.id}-amount-txt`"
          class="shrink-0 text-sm font-semibold text-success"
        >
          {{ entry.amountLabel }}
        </p>
      </li>
    </ul>
    <div v-if="hasMore" class="flex justify-center p-3">
      <UiButton
        variant="secondary"
        size="sm"
        :loading="isLoadingMore"
        testid-prefix="progress--xp-list--more"
        @click="$emit('loadMore')"
      >
        {{ $t("generic.actions.loadMore") }}
      </UiButton>
    </div>
  </UiCard>
</template>
