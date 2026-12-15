<script setup lang="ts">
import { PhotoPicker, type UploadedPhoto } from "~/domains/photos";
import { useChallengeSubmit } from "../composables/useChallengeSubmit";

/**
 * Picks and uploads the photo, then sends it as the entry of the challenge. Errors are shown inline. Once sent
 * (now or earlier) the picker gives way to a note, but the XP message stays.
 */
const props = defineProps<{ challengeId: string; alreadySubmitted: boolean }>();

const { submit, isLoading, earnedXp, errorMessage } = useChallengeSubmit();

function onUploaded(photo: UploadedPhoto): void {
  void submit(props.challengeId, photo.id);
}
</script>

<template>
  <div class="flex flex-col gap-3" data-testid="challenges--submit--form-misc">
    <h2 data-testid="challenges--submit--title-txt" class="text-lg font-semibold">
      {{ $t("challenges.submit.title") }}
    </h2>
    <p
      v-if="props.alreadySubmitted && earnedXp === null"
      data-testid="challenges--submit--already-txt"
      class="text-sm text-text-secondary"
    >
      {{ $t("challenges.errors.alreadySubmitted") }}
    </p>
    <PhotoPicker
      v-else-if="earnedXp === null"
      :label="$t('challenges.submit.choose')"
      testid-prefix="challenges--submit--picker"
      @uploaded="onUploaded"
    />
    <p
      v-if="isLoading"
      data-testid="challenges--submit--sending-txt"
      class="text-sm text-text-secondary"
    >
      {{ $t("challenges.submit.sending") }}
    </p>
    <p
      v-if="errorMessage"
      role="alert"
      data-testid="challenges--submit--error-txt"
      class="text-sm text-danger"
    >
      {{ errorMessage }}
    </p>
    <p
      v-if="earnedXp !== null"
      role="status"
      data-testid="challenges--submit--xp-txt"
      class="rounded-card bg-success-soft px-4 py-3 text-sm text-success"
    >
      {{ $t("challenges.submit.earned", { xp: earnedXp }) }}
    </p>
  </div>
</template>
