<script setup lang="ts">
import { computed, type Component } from "vue";
import {
  ArrowLeft,
  Award,
  Bell,
  BookOpen,
  Calendar,
  Camera,
  Check,
  ChevronLeft,
  ChevronRight,
  Clock,
  CreditCard,
  Film,
  Flame,
  Globe,
  Heart,
  House,
  Image,
  LogOut,
  Lock,
  MessageCircle,
  Paperclip,
  Pencil,
  Play,
  Plus,
  Search,
  Send,
  Settings,
  Smile,
  Sparkles,
  Star,
  Target,
  Trash2,
  Trophy,
  Upload,
  User,
  Users,
  Video,
  X,
} from "@lucide/vue";

/** The closed set of icons the app uses; an unknown name renders nothing, so it is typed rather than free text. */
const ICONS = {
  "arrow-left": ArrowLeft,
  award: Award,
  bell: Bell,
  "book-open": BookOpen,
  calendar: Calendar,
  camera: Camera,
  check: Check,
  "chevron-left": ChevronLeft,
  "chevron-right": ChevronRight,
  clock: Clock,
  "credit-card": CreditCard,
  film: Film,
  flame: Flame,
  globe: Globe,
  heart: Heart,
  home: House,
  image: Image,
  "log-out": LogOut,
  lock: Lock,
  "message-circle": MessageCircle,
  paperclip: Paperclip,
  pencil: Pencil,
  play: Play,
  plus: Plus,
  search: Search,
  send: Send,
  settings: Settings,
  smile: Smile,
  sparkles: Sparkles,
  star: Star,
  target: Target,
  trash: Trash2,
  trophy: Trophy,
  upload: Upload,
  user: User,
  users: Users,
  video: Video,
  x: X,
} satisfies Record<string, Component>;

export type IconName = keyof typeof ICONS;

const props = withDefaults(defineProps<{ name: IconName; size?: number; filled?: boolean }>(), {
  size: 20,
  filled: false,
});

const icon = computed(() => ICONS[props.name]);
</script>

<template>
  <component
    :is="icon"
    :size="size"
    :stroke-width="1.75"
    :fill="filled ? 'currentColor' : 'none'"
    aria-hidden="true"
    class="shrink-0"
  />
</template>
