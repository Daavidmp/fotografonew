<script setup lang="ts">
import { PhotoPicker, type UploadedPhoto } from "~/domains/photos";
import { useReferenceAttempt } from "../composables/useReferenceAttempt";

/** "My attempt": picks and uploads the photo, sends it as an attempt at this reference and shows the XP earned. */
const props = defineProps<{ referenceId: string }>();
const emit = defineEmits<{ sent: [] }>();

const { attempt, isLoading, earnedXp, errorMessage } = useReferenceAttempt();

async function onUploaded(photo: UploadedPhoto): Promise<void> {
  await attempt(props.referenceId, photo.id);
  // `earnedXp` stays null when the backend refused the photo, and then there is nothing new to list.
  if (earnedXp.value !== null) emit("sent");
}
</script>

<template>
  <div class="flex flex-col gap-3" data-testid="references--attempt--form-misc">
    <h2 data-testid="references--attempt--title-txt" class="text-lg font-semibold">
      {{ $t("references.attempt.title") }}
    </h2>
    <p class="text-sm text-text-secondary" data-testid="references--attempt--hint-txt">
      {{ $t("references.attempt.hint") }}
    </p>
    <PhotoPicker
      :label="$t('references.attempt.choose')"
      testid-prefix="references--attempt--picker"
      @uploaded="onUploaded"
    />
    <p
      v-if="isLoading"
      data-testid="references--attempt--sending-txt"
      class="text-sm text-text-secondary"
    >
      {{ $t("references.attempt.sending") }}
    </p>
    <p
      v-if="errorMessage"
      role="alert"
      data-testid="references--attempt--error-txt"
      class="text-sm text-danger"
    >
      {{ errorMessage }}
    </p>
    <p
      v-if="earnedXp !== null"
      role="status"
      data-testid="references--attempt--xp-txt"
      class="rounded-card bg-success-soft px-4 py-3 text-sm text-success"
    >
      {{ $t("references.attempt.earned", { xp: earnedXp }) }}
    </p>
  </div>
</template>
