<script setup lang="ts">
import UiButton from "~/shared/components/actions/UiButton.vue";
import UiIconButton from "~/shared/components/actions/UiIconButton.vue";
import UiIcon from "~/shared/components/display/UiIcon.vue";
import type { SlotDraft } from "../transformers/agenda.transformer";

// The kernel's UiInput has no datetime-local type, so the native input is styled here with the same tokens.
const INPUT_CLASSES =
  "h-11 w-full rounded-control border border-border-strong bg-surface-card px-3 text-sm text-text-primary focus:border-accent focus:outline-none";

defineProps<{ drafts: SlotDraft[]; error: string | null; loading: boolean }>();

const emit = defineEmits<{ add: []; remove: [key: number]; submit: [] }>();
</script>

<template>
  <form
    class="flex flex-col gap-3"
    data-testid="agenda--slots--form-misc"
    @submit.prevent="emit('submit')"
  >
    <div
      v-for="(draft, index) in drafts"
      :key="draft.key"
      class="grid grid-cols-[1fr_auto] items-end gap-2 sm:grid-cols-[1fr_1fr_auto]"
      :data-testid="`agenda--slots--draft-${index}-misc`"
    >
      <label class="flex flex-col gap-1 text-xs text-text-muted">
        {{ $t("bookings.agenda.slots.start") }}
        <input
          v-model="draft.start"
          type="datetime-local"
          :class="INPUT_CLASSES"
          :data-testid="`agenda--slots--start-${index}-input`"
        />
      </label>
      <label class="col-start-1 flex flex-col gap-1 text-xs text-text-muted sm:col-start-auto">
        {{ $t("bookings.agenda.slots.end") }}
        <input
          v-model="draft.end"
          type="datetime-local"
          :class="INPUT_CLASSES"
          :data-testid="`agenda--slots--end-${index}-input`"
        />
      </label>
      <UiIconButton
        icon="trash"
        :label="$t('bookings.agenda.slots.removeDraft')"
        :testid-prefix="`agenda--slots--remove-draft-${index}`"
        @click="emit('remove', draft.key)"
      />
    </div>
    <p
      v-if="error"
      role="alert"
      data-testid="agenda--slots--error-txt"
      class="rounded-control bg-danger-soft px-3 py-2 text-sm text-danger"
    >
      {{ error }}
    </p>
    <div class="flex flex-col gap-2 sm:flex-row">
      <UiButton variant="secondary" testid-prefix="agenda--slots--add-draft" @click="emit('add')">
        <UiIcon name="plus" :size="16" />{{ $t("bookings.agenda.slots.addAnother") }}
      </UiButton>
      <UiButton type="submit" :loading="loading" testid-prefix="agenda--slots--publish">{{
        $t("bookings.agenda.slots.publish")
      }}</UiButton>
    </div>
  </form>
</template>
