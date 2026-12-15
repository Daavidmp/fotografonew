<script setup lang="ts">
import { onMounted } from "vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import { useAgendaBookings } from "../composables/useAgendaBookings";
import AgendaBookingRow from "./AgendaBookingRow.vue";

const {
  views,
  isLoading,
  hasError,
  load,
  actionError,
  clearError,
  complete,
  noShow,
  saveMeetingUrl,
} = useAgendaBookings();

onMounted(load);

function run(action: () => Promise<unknown>): void {
  clearError();
  void action();
}
</script>

<template>
  <FeatureAsyncState
    :is-loading="isLoading"
    :has-error="hasError"
    :is-empty="views.length === 0"
    :empty-title="$t('bookings.agenda.bookings.empty')"
    testid-prefix="agenda--bookings--state"
    @retry="load"
  >
    <div class="flex flex-col gap-4" data-testid="agenda--bookings--list-misc">
      <p
        v-if="actionError"
        role="alert"
        data-testid="agenda--bookings--error-txt"
        class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
      >
        {{ actionError }}
      </p>
      <AgendaBookingRow
        v-for="booking in views"
        :key="booking.id"
        :booking="booking"
        @complete="(id) => run(() => complete(id))"
        @no-show="(id) => run(() => noShow(id))"
        @save-url="(id, url) => run(() => saveMeetingUrl(id, url))"
      />
    </div>
  </FeatureAsyncState>
</template>
