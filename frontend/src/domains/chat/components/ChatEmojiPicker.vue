<script setup lang="ts">
import "emoji-picker-element";
import type Picker from "emoji-picker-element/picker";
import { onBeforeUnmount, onMounted, ref } from "vue";
import { useI18n } from "vue-i18n";

/**
 * Wraps the `<emoji-picker>` web component. It is created by hand rather than in the template so the build needs no
 * custom-element configuration. Its emoji data is fetched by the component itself the first time it opens.
 */
const props = withDefaults(defineProps<{ testidPrefix?: string }>(), {
  testidPrefix: "chat--emoji-picker",
});
const emit = defineEmits<{ pick: [emoji: string] }>();

const { locale } = useI18n({ useScope: "global" });
const host = ref<HTMLElement | null>(null);

function onEmojiClick(event: Event): void {
  const unicode = (event as CustomEvent<{ unicode?: string }>).detail.unicode;
  if (unicode) emit("pick", unicode);
}

onMounted(async () => {
  const picker = document.createElement("emoji-picker") as Picker;
  picker.className = "dark";
  picker.addEventListener("emoji-click", onEmojiClick);
  host.value?.appendChild(picker);
  // The picker ships its own texts per language; unknown ones keep its English default.
  const language =
    locale.value === "es"
      ? await import("emoji-picker-element/i18n/es")
      : await import("emoji-picker-element/i18n/en");
  picker.locale = locale.value;
  picker.i18n = language.default;
});

onBeforeUnmount(() => host.value?.replaceChildren());
</script>

<template>
  <div ref="host" :data-testid="`${props.testidPrefix}-misc`" />
</template>
