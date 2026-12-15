<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, useId, watch } from "vue";
import UiIcon, { type IconName } from "~/shared/components/display/UiIcon.vue";

const model = defineModel<string>({ required: true });

const props = withDefaults(
  defineProps<{
    id: string;
    /** Already-resolved `{ id, label }` pairs. */
    options: OptionsCollection;
    /** Shown while nothing is chosen, i.e. while the model is "". */
    placeholder?: string;
    /** Optional leading icon, e.g. a filter or a globe. */
    icon?: IconName;
    disabled?: boolean;
    invalid?: boolean;
    /** Search box at the top of the list. Left out, it turns on by itself for long lists. */
    searchable?: boolean;
    searchPlaceholder?: string;
    testidPrefix?: string;
  }>(),
  {
    placeholder: undefined,
    icon: undefined,
    disabled: false,
    invalid: false,
    searchable: undefined,
    searchPlaceholder: undefined,
    testidPrefix: "select",
  },
);

/** Room the list needs below the field; with less, and more room above, it opens upwards. */
const PANEL_ROOM_PX = 280;
/** From this many options a list is long enough to deserve a search box. */
const SEARCH_FROM = 7;

/** Case- and accent-blind, so "exposicion" finds "Exposición". */
const fold = (text: string) =>
  text
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLocaleLowerCase();

const listId = `${useId()}-list`;
const root = ref<HTMLElement | null>(null);
const list = ref<HTMLElement | null>(null);
const field = ref<HTMLButtonElement | null>(null);
const searchInput = ref<HTMLInputElement | null>(null);
const query = ref("");
const isOpen = ref(false);
const opensUp = ref(false);
const activeIndex = ref(-1);

const showSearch = computed(() => props.searchable ?? props.options.length >= SEARCH_FROM);
const visible = computed(() => {
  const wanted = fold(query.value.trim());
  return wanted
    ? props.options.filter((option) => fold(option.label).includes(wanted))
    : props.options;
});
const selected = computed(() => props.options.find((option) => option.id === model.value));
const selectedIndex = computed(() =>
  visible.value.findIndex((option) => option.id === model.value),
);
const optionId = (index: number) => `${listId}-${index}`;

function open(): void {
  if (props.disabled || isOpen.value) return;
  const rect = root.value?.getBoundingClientRect();
  opensUp.value =
    !!rect &&
    window.innerHeight - rect.bottom < PANEL_ROOM_PX &&
    rect.top > window.innerHeight - rect.bottom;
  query.value = "";
  activeIndex.value = Math.max(0, selectedIndex.value);
  isOpen.value = true;
  if (showSearch.value) nextTick(() => searchInput.value?.focus());
}

function close(): void {
  isOpen.value = false;
  query.value = "";
}

function choose(index: number): void {
  const option = visible.value[index];
  if (!option) return;
  model.value = option.id;
  close();
  // Picking from the search box would otherwise leave the focus on an input that no longer exists.
  field.value?.focus();
}

function move(delta: number): void {
  const count = visible.value.length;
  if (count === 0) return;
  activeIndex.value = (activeIndex.value + delta + count) % count;
}

/** Type a letter to jump to the next option that starts with it. */
function jumpTo(letter: string): void {
  const count = visible.value.length;
  for (let step = 1; step <= count; step++) {
    const index = (activeIndex.value + step) % count;
    if (visible.value[index]?.label.toLocaleLowerCase().startsWith(letter)) {
      activeIndex.value = index;
      return;
    }
  }
}

function onKeydown(event: KeyboardEvent): void {
  if (props.disabled) return;
  // In the search box, letters and the space bar type; only the navigation keys belong to the list.
  const typing = event.target === searchInput.value;
  if (typing && (event.key === " " || event.key.length === 1)) return;
  switch (event.key) {
    case "ArrowDown":
      if (isOpen.value) move(1);
      else open();
      break;
    case "ArrowUp":
      if (isOpen.value) move(-1);
      else open();
      break;
    case "Home":
      if (isOpen.value) activeIndex.value = 0;
      break;
    case "End":
      if (isOpen.value) activeIndex.value = visible.value.length - 1;
      break;
    case "Enter":
    case " ":
      if (isOpen.value) choose(activeIndex.value);
      else open();
      break;
    case "Escape":
      if (!isOpen.value) return;
      close();
      field.value?.focus();
      break;
    case "Tab":
      close();
      return;
    default:
      if (event.key.length !== 1) return;
      if (!isOpen.value) open();
      jumpTo(event.key.toLocaleLowerCase());
  }
  event.preventDefault();
}

function onPointerDownOutside(event: PointerEvent): void {
  if (root.value && !root.value.contains(event.target as Node)) close();
}

// Listen outside only while open, and keep the active option in view when moving with the keyboard.
watch(isOpen, (value) => {
  if (value) document.addEventListener("pointerdown", onPointerDownOutside);
  else document.removeEventListener("pointerdown", onPointerDownOutside);
});
watch(query, () => (activeIndex.value = visible.value.length ? 0 : -1));
watch(activeIndex, async (index) => {
  await nextTick();
  const item = list.value?.children[index] as HTMLElement | undefined;
  item?.scrollIntoView?.({ block: "nearest" });
});
onBeforeUnmount(() => document.removeEventListener("pointerdown", onPointerDownOutside));
</script>

<template>
  <div
    ref="root"
    class="relative w-full"
    :class="isOpen ? 'z-40' : ''"
    :data-testid="`${testidPrefix}-misc`"
  >
    <button
      :id="id"
      ref="field"
      type="button"
      role="combobox"
      aria-haspopup="listbox"
      :aria-expanded="isOpen"
      :aria-controls="listId"
      :aria-activedescendant="isOpen && activeIndex >= 0 ? optionId(activeIndex) : undefined"
      :aria-invalid="invalid"
      :disabled="disabled"
      :data-testid="`${testidPrefix}-select`"
      class="group flex h-11 w-full cursor-pointer items-center gap-2.5 border bg-surface-card pr-3 pl-3.5 text-left text-sm shadow-sm transition-[border-color,box-shadow,background-color,border-radius] duration-150 focus:outline-none focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-50"
      :class="[
        isOpen
          ? [
              'border-accent bg-surface-raised shadow-lg shadow-accent/15',
              opensUp
                ? 'rounded-b-control rounded-t-none border-t-transparent'
                : 'rounded-t-control rounded-b-none border-b-transparent',
            ]
          : [
              'rounded-control',
              invalid
                ? 'border-danger focus-visible:ring-4 focus-visible:ring-danger/20'
                : 'border-border-strong hover:border-text-muted hover:bg-surface-raised focus-visible:border-accent focus-visible:ring-4 focus-visible:ring-accent/20',
            ],
      ]"
      @click="isOpen ? close() : open()"
      @keydown="onKeydown"
    >
      <UiIcon
        v-if="icon"
        :name="icon"
        :size="18"
        class="shrink-0 transition-colors"
        :class="isOpen ? 'text-accent' : 'text-text-muted'"
      />
      <span
        class="min-w-0 flex-1 truncate"
        :class="selected ? 'text-text-primary' : 'text-text-muted'"
        :data-testid="`${testidPrefix}-value-txt`"
      >
        {{ selected?.label ?? placeholder ?? "" }}
      </span>
      <span
        class="flex size-6 shrink-0 items-center justify-center rounded-md transition-[color,background-color,transform] duration-200"
        :class="
          isOpen
            ? 'rotate-180 bg-accent-soft text-accent'
            : 'text-text-muted group-hover:text-text-secondary'
        "
      >
        <UiIcon name="chevron-down" :size="16" />
      </span>
    </button>

    <Transition
      enter-active-class="transition duration-150 ease-out"
      leave-active-class="transition duration-100 ease-in"
      :enter-from-class="opensUp ? 'opacity-0 translate-y-1' : 'opacity-0 -translate-y-1'"
      :leave-to-class="opensUp ? 'opacity-0 translate-y-1' : 'opacity-0 -translate-y-1'"
    >
      <!-- Glued to the field: same accent border, no seam where they meet. -->
      <div
        v-if="isOpen"
        :data-testid="`${testidPrefix}-panel-misc`"
        class="absolute inset-x-0 flex flex-col border border-accent bg-surface-raised p-1.5 shadow-2xl shadow-black/50"
        :class="
          opensUp
            ? 'bottom-full flex-col-reverse rounded-t-control border-b-0 pb-1'
            : 'top-full rounded-b-control border-t-0 pt-1'
        "
      >
        <div class="mx-1.5 h-px shrink-0 bg-border-strong" :class="opensUp ? 'mt-1' : 'mb-1'" />
        <label
          v-if="showSearch"
          class="mb-1.5 flex h-10 shrink-0 items-center gap-2 rounded-lg border border-border-strong bg-surface-card px-3 text-text-muted focus-within:border-accent"
        >
          <UiIcon name="search" :size="16" class="shrink-0" />
          <input
            ref="searchInput"
            v-model="query"
            type="text"
            autocomplete="off"
            role="searchbox"
            :aria-controls="listId"
            :aria-activedescendant="activeIndex >= 0 ? optionId(activeIndex) : undefined"
            :placeholder="searchPlaceholder ?? $t('generic.searchPlaceholder')"
            :aria-label="searchPlaceholder ?? $t('generic.searchPlaceholder')"
            :data-testid="`${testidPrefix}-search`"
            class="min-w-0 flex-1 bg-transparent text-sm text-text-primary placeholder:text-text-muted focus:outline-none"
            @keydown="onKeydown"
          />
        </label>
        <ul
          :id="listId"
          ref="list"
          role="listbox"
          :aria-labelledby="id"
          :data-testid="`${testidPrefix}-list-misc`"
          class="flex max-h-60 flex-col overflow-y-auto overscroll-contain [scrollbar-color:var(--color-border-strong)_transparent] [scrollbar-width:thin]"
        >
          <li
            v-for="(option, index) in visible"
            :id="optionId(index)"
            :key="option.id"
            role="option"
            :aria-selected="option.id === model"
            :data-testid="`${testidPrefix}-option-${option.id}-btn`"
            class="flex cursor-pointer items-center gap-2 rounded-lg px-3 py-2.5 text-sm transition-colors"
            :class="[
              index === activeIndex
                ? 'bg-surface-overlay text-text-primary'
                : 'text-text-secondary',
              option.id === model ? 'font-semibold text-accent' : '',
            ]"
            @pointerenter="activeIndex = index"
            @click="choose(index)"
          >
            <span class="min-w-0 flex-1 truncate">{{ option.label }}</span>
            <UiIcon
              v-if="option.id === model"
              name="check"
              :size="16"
              class="shrink-0 text-accent"
            />
          </li>
          <li
            v-if="!visible.length"
            role="presentation"
            :data-testid="`${testidPrefix}-empty-txt`"
            class="px-3 py-3 text-sm text-text-muted"
          >
            {{ $t("generic.noMatches") }}
          </li>
        </ul>
      </div>
    </Transition>
  </div>
</template>
