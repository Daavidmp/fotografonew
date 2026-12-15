<script setup lang="ts">
import { onMounted } from "vue";
import { useRoute } from "vue-router";
import UiButton from "~/shared/components/actions/UiButton.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import BookingCancelModal from "../components/BookingCancelModal.vue";
import BookingCard from "../components/BookingCard.vue";
import { useMyBookings } from "../composables/useMyBookings";

const route = useRoute();
const {
  views,
  isLoading,
  hasError,
  load,
  cancelTarget,
  askCancel,
  dismissCancel,
  confirmCancel,
  isCancelling,
  cancelError,
} = useMyBookings();

onMounted(load);
</script>

<template>
  <LayoutPage :title="$t('bookings.list.title')" testid-prefix="bookings--page">
    <template #actions>
      <UiButton
        variant="secondary"
        size="sm"
        :to="{ name: 'teachers' }"
        testid-prefix="bookings--page--find-teacher"
      >
        {{ $t("bookings.list.findTeacher") }}
      </UiButton>
    </template>

    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      :is-empty="views.length === 0"
      :empty-title="$t('bookings.list.empty')"
      testid-prefix="bookings--page--state"
      @retry="load"
    >
      <div class="flex flex-col gap-4" data-testid="bookings--page--list-misc">
        <BookingCard
          v-for="booking in views"
          :key="booking.id"
          :booking="booking"
          :highlighted="route.query.highlight === booking.id"
          @cancel="askCancel"
        />
      </div>
    </FeatureAsyncState>

    <BookingCancelModal
      v-if="cancelTarget"
      :teacher-name="cancelTarget.counterpartName"
      :when-label="`${cancelTarget.dayLabel}, ${cancelTarget.timeLabel}`"
      :error="cancelError"
      :loading="isCancelling"
      @confirm="confirmCancel"
      @close="dismissCancel"
    />
  </LayoutPage>
</template>
