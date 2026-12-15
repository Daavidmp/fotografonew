import { nextTick, type Ref } from "vue";

/** Inserts text at the caret (or over the selection) of a textarea bound to `model`, and puts the caret after it. */
export function useEmojiInsert(model: Ref<string>, element: () => HTMLTextAreaElement | null) {
  async function insert(emoji: string): Promise<void> {
    const field = element();
    // Without a focused field the caret is unknown: append.
    const start = field?.selectionStart ?? model.value.length;
    const end = field?.selectionEnd ?? model.value.length;
    model.value = model.value.slice(0, start) + emoji + model.value.slice(end);
    await nextTick();
    const caret = start + emoji.length;
    field?.focus();
    field?.setSelectionRange(caret, caret);
  }

  return { insert };
}
