<script setup lang="ts">
import { onBeforeUnmount, onMounted } from "vue";
import UiIconButton from "../actions/UiIconButton.vue";

const props = withDefaults(defineProps<{ title: string; testidPrefix?: string }>(), {
  testidPrefix: "modal",
});

const emit = defineEmits<{ close: [] }>();

function closeOnEscape(event: KeyboardEvent): void {
  if (event.key === "Escape") emit("close");
}

onMounted(() => document.addEventListener("keydown", closeOnEscape));
onBeforeUnmount(() => document.removeEventListener("keydown", closeOnEscape));
</script>

<template>
  <Teleport to="body">
    <div
      class="fixed inset-0 z-50 flex items-end justify-center bg-black/70 p-0 sm:items-center sm:p-4"
      :data-testid="`${props.testidPrefix}-modal`"
      @click.self="emit('close')"
    >
      <div
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        class="max-h-[90dvh] w-full overflow-y-auto rounded-t-card border border-border-subtle bg-surface-card p-5 sm:max-w-lg sm:rounded-card"
      >
        <header class="mb-4 flex items-center justify-between gap-4">
          <h2 :data-testid="`${props.testidPrefix}-title-txt`" class="text-lg font-semibold">
            {{ title }}
          </h2>
          <UiIconButton
            icon="x"
            :label="$t('generic.actions.close')"
            :testid-prefix="`${props.testidPrefix}-close`"
            @click="emit('close')"
          />
        </header>
        <slot />
      </div>
    </div>
  </Teleport>
</template>
