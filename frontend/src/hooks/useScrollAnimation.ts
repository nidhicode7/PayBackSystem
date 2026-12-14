import { ref, onMounted, onBeforeUnmount, watch } from "vue";

export function useScrollAnimation(threshold = 0.1) {
  const target = ref<HTMLElement | null>(null);
  const isVisible = ref(false);
  let observer: IntersectionObserver | null = null;

  const setupObserver = () => {
    if (observer) return;
    observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          isVisible.value = true;
          observer?.unobserve(entry.target);
        }
      },
      { threshold },
    );
  };

  const cleanup = () => {
    observer?.disconnect();
    observer = null;
  };

  onMounted(() => {
    setupObserver();
    if (target.value) observer?.observe(target.value);
  });

  watch(target, (el) => {
    if (!el) return;
    setupObserver();
    observer?.observe(el);
  });

  onBeforeUnmount(cleanup);

  return { target, isVisible };
}

export function useCountUp(end: number, duration = 2000, isVisible = false) {
  const count = ref(0);
  let startTime: number | null = null;
  let rafId: number | null = null;

  const step = (timestamp: number) => {
    if (startTime === null) startTime = timestamp;
    const progress = Math.min((timestamp - startTime) / duration, 1);
    count.value = Math.floor(progress * end);
    if (progress < 1) {
      rafId = requestAnimationFrame(step);
    }
  };

  const start = () => {
    if (!isVisible) return;
    cancel();
    startTime = null;
    rafId = requestAnimationFrame(step);
  };

  const cancel = () => {
    if (rafId !== null) cancelAnimationFrame(rafId);
    rafId = null;
  };

  watch(
    () => isVisible,
    (visible) => {
      if (visible) start();
    },
    { immediate: true },
  );

  onBeforeUnmount(cancel);

  return count;
}
