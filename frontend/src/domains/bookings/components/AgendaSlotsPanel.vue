<script setup lang="ts">
import { onMounted } from "vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useAgendaSlots } from "../composables/useAgendaSlots";
import SlotForm from "./SlotForm.vue";
import SlotRow from "./SlotRow.vue";

const {
  rows,
  drafts,
  draftError,
  actionError,
  isLoading,
  hasError,
  load,
  isPublishing,
  addDraft,
  removeDraft,
  submit,
  remove,
} = useAgendaSlots();

onMounted(load);
</script>

<template>
  <div class="flex flex-col gap-6">
    <UiCard testid-prefix="agenda--slots--publish-card">
      <h2 data-testid="agenda--slots--publish-title-txt" class="mb-3 text-base font-semibold">
        {{ $t("bookings.agenda.slots.publishTitle") }}
      </h2>
      <SlotForm
        :drafts="drafts"
        :error="draftError ?? actionError"
        :loading="isPublishing"
        @add="addDraft"
        @remove="removeDraft"
        @submit="submit"
      />
    </UiCard>

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="rows.length === 0"
      :empty-title="$t('bookings.agenda.slots.empty')"
      testid-prefix="agenda--slots--state"
      @retry="load"
    >
      <UiCard testid-prefix="agenda--slots--list">
        <h2 data-testid="agenda--slots--list-title-txt" class="mb-1 text-base font-semibold">
          {{ $t("bookings.agenda.slots.listTitle") }}
        </h2>
        <ul class="divide-y divide-border-subtle" data-testid="agenda--slots--list-table">
          <SlotRow v-for="row in rows" :key="row.id" :row="row" @remove="remove" />
        </ul>
      </UiCard>
    </FeatureAsyncState>
  </div>
</template>
