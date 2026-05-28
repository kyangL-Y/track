import { ref, onUnmounted } from 'vue';
import type { Ref } from 'vue';
import type { IScrollState } from '../interface';

const AUTO_SCROLL_INTERVAL = 40;
const AUTO_SCROLL_SPEED = 20;

export type AutoScrollDirection = 'left' | 'right' | 'up' | 'down' | null;

export const useAutoScroll = (
  scrollBy: (deltaX: number, deltaY: number) => void,
  scrollState: Ref<IScrollState>
) => {
  const autoScrollDirection = ref<AutoScrollDirection>(null);
  let timer: ReturnType<typeof setInterval> | null = null;

  const stopAutoScroll = () => {
    autoScrollDirection.value = null;
    if (timer !== null) {
      clearInterval(timer);
      timer = null;
    }
  };

  const startAutoScroll = (direction: AutoScrollDirection) => {
    if (direction === autoScrollDirection.value) return;
    stopAutoScroll();
    if (!direction) return;
    autoScrollDirection.value = direction;
    timer = setInterval(() => {
      switch (direction) {
        case 'left':  scrollBy(-AUTO_SCROLL_SPEED, 0); break;
        case 'right': scrollBy(AUTO_SCROLL_SPEED, 0);  break;
        case 'up':    scrollBy(0, -AUTO_SCROLL_SPEED);  break;
        case 'down':  scrollBy(0, AUTO_SCROLL_SPEED);   break;
      }
    }, AUTO_SCROLL_INTERVAL);
  };

  onUnmounted(stopAutoScroll);

  return { autoScrollDirection, startAutoScroll, stopAutoScroll };
};
