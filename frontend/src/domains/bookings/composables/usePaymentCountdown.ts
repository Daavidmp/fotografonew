import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { formatCountdown, remainingPaymentMs } from "../transformers/bookings.transformer";

const TICK_MS = 1000;

/** Live `mm:ss` until an unpaid booking created at `createdAt` is released; stops ticking once it reaches zero. */
export function usePaymentCountdown(createdAt: () => string) {
  const now = ref(Date.now());
  let timer: ReturnType<typeof setInterval> | undefined;

  const remainingMs = computed(() => remainingPaymentMs(createdAt(), now.value));
  const label = computed(() => formatCountdown(remainingMs.value));
  const isExpired = computed(() => remainingMs.value === 0);

  function stop(): void {
    if (timer !== undefined) clearInterval(timer);
    timer = undefined;
  }

  onMounted(() => {
    now.value = Date.now();
    timer = setInterval(() => {
      now.value = Date.now();
      if (remainingMs.value === 0) stop();
    }, TICK_MS);
  });
  onBeforeUnmount(stop);

  return { label, isExpired };
}
