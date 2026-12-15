<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from "vue";

const model = defineModel<string>({ required: true });

const props = withDefaults(
  defineProps<{
    id: string;
    rows?: number;
    maxlength?: number;
    placeholder?: string;
    disabled?: boolean;
    invalid?: boolean;
    /** Grow with the text up to `maxHeight` px, with no resize handle (a chat box). Scrolls only past that. */
    autoGrow?: boolean;
    maxHeight?: number;
    testidPrefix?: string;
  }>(),
  {
    rows: 4,
    maxlength: undefined,
    placeholder: undefined,
    disabled: false,
    invalid: false,
    autoGrow: false,
    maxHeight: 160,
    testidPrefix: "textarea",
  },
);

const el = ref<HTMLTextAreaElement | null>(null);
const overflowing = ref(false);

function fit(): void {
  const area = el.value;
  if (!props.autoGrow || !area) return;
  area.style.height = "auto";
  const wanted = area.scrollHeight + (area.offsetHeight - area.clientHeight);
  area.style.height = `${Math.min(wanted, props.maxHeight)}px`;
  overflowing.value = wanted > props.maxHeight;
}

watch(model, () => nextTick(fit));
onMounted(fit);
</script>

<template>
  <textarea
    :id="id"
    ref="el"
    v-model="model"
    :rows="rows"
    :maxlength="maxlength"
    :placeholder="placeholder"
    :disabled="disabled"
    :aria-invalid="invalid"
    :data-testid="`${testidPrefix}-input`"
    class="block w-full rounded-control border bg-surface-card px-3.5 text-sm text-text-primary placeholder:text-text-muted focus:border-accent focus:outline-none disabled:opacity-50"
    :class="[
      invalid ? 'border-danger' : 'border-border-strong',
      autoGrow
        ? [
            'min-h-11 resize-none py-2.5 leading-6 [scrollbar-width:thin]',
            overflowing ? 'overflow-y-auto' : 'overflow-hidden',
          ]
        : 'resize-y py-3',
    ]"
  />
</template>
