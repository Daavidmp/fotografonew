<script setup lang="ts">
import { onMounted, watch } from "vue";
import { useRoute } from "vue-router";
import { ChatOpenButton } from "~/domains/chat";
import UiAvatar from "~/shared/components/display/UiAvatar.vue";
import UiBadge from "~/shared/components/display/UiBadge.vue";
import UiCard from "~/shared/components/display/UiCard.vue";
import FeatureAsyncState from "~/shared/components/feedback/FeatureAsyncState.vue";
import LayoutPage from "~/shared/components/layout/LayoutPage.vue";
import BookingConfirmModal from "../components/BookingConfirmModal.vue";
import SlotDayGroup from "../components/SlotDayGroup.vue";
import { useTeacherProfile } from "../composables/useTeacherProfile";

const route = useRoute();
const teacherId = () => String(route.params.id);

const {
  profile,
  isLoading,
  hasError,
  load,
  selected,
  note,
  select,
  cancelSelection,
  confirm,
  isBooking,
  bookError,
} = useTeacherProfile(teacherId);

onMounted(load);
watch(teacherId, load);
</script>

<template>
  <LayoutPage
    :title="profile?.name ?? $t('bookings.teachers.title')"
    :back-to="{ name: 'teachers' }"
    testid-prefix="teacher--page"
  >
    <FeatureAsyncState
      :is-loading="isLoading"
      :has-error="hasError"
      testid-prefix="teacher--page--state"
      @retry="load"
    >
      <template v-if="profile">
        <UiCard testid-prefix="teacher--page--about">
          <div class="flex flex-col gap-4 sm:flex-row sm:items-start">
            <UiAvatar
              :name="profile.name"
              :src="profile.avatarUrl"
              :size="72"
              testid-prefix="teacher--page--avatar"
            />
            <div class="flex min-w-0 flex-1 flex-col gap-2">
              <p data-testid="teacher--page--headline-txt" class="text-lg font-semibold">
                {{ profile.headline }}
              </p>
              <p
                v-if="profile.bio"
                data-testid="teacher--page--bio-txt"
                class="whitespace-pre-line text-sm text-text-secondary"
              >
                {{ profile.bio }}
              </p>
              <div class="flex flex-wrap items-center gap-2">
                <UiBadge tone="accent" testid-prefix="teacher--page--price">{{
                  profile.priceLabel
                }}</UiBadge>
                <UiBadge testid-prefix="teacher--page--minutes">{{ profile.minutesLabel }}</UiBadge>
                <UiBadge
                  v-for="topic in profile.topics"
                  :key="topic"
                  :testid-prefix="`teacher--page--topic-${topic}`"
                  >{{ topic }}</UiBadge
                >
              </div>
              <div>
                <ChatOpenButton
                  :user-id="profile.id"
                  :label="$t('bookings.teacher.write')"
                  testid-prefix="teacher--page--chat"
                />
              </div>
            </div>
          </div>
        </UiCard>

        <UiCard testid-prefix="teacher--page--slots">
          <h2 data-testid="teacher--page--slots-title-txt" class="mb-3 text-base font-semibold">
            {{ $t("bookings.teacher.slotsTitle") }}
          </h2>
          <p
            v-if="bookError && !selected"
            role="alert"
            data-testid="teacher--page--book-error-txt"
            class="mb-3 rounded-control bg-warning-soft px-3 py-2 text-sm text-warning"
          >
            {{ bookError }}
          </p>
          <p
            v-if="!profile.isBookable"
            data-testid="teacher--page--no-price-txt"
            class="text-sm text-text-muted"
          >
            {{ $t("bookings.teacher.noPrice") }}
          </p>
          <p
            v-else-if="profile.days.length === 0"
            data-testid="teacher--page--no-slots-txt"
            class="text-sm text-text-muted"
          >
            {{ $t("bookings.teacher.noSlots") }}
          </p>
          <div v-else class="flex flex-col gap-4" data-testid="teacher--page--days-misc">
            <SlotDayGroup v-for="day in profile.days" :key="day.key" :day="day" @select="select" />
          </div>
        </UiCard>

        <BookingConfirmModal
          v-if="selected"
          v-model:note="note"
          :slot-label="selected.label"
          :price-label="profile.priceLabel"
          :error="bookError"
          :loading="isBooking"
          @confirm="confirm"
          @close="cancelSelection"
        />
      </template>
    </FeatureAsyncState>
  </LayoutPage>
</template>
