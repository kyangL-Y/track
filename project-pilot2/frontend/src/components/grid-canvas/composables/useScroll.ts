import { ref, shallowRef } from 'vue';
import type { Ref } from 'vue';
import type { IScrollState } from '../interface';
import { DEFAULT_SCROLL_STATE } from '../configs';
import { getWheelDelta } from '../utils';
import type { CoordinateManager } from '../managers';

export const useScroll = (coordInstance: Ref<CoordinateManager>) => {
  const scrollState = ref<IScrollState>({ ...DEFAULT_SCROLL_STATE });
  const scrollerRef = shallowRef<HTMLDivElement | null>(null);

  const scrollTo = (scrollLeft: number, scrollTop: number) => {
    if (scrollerRef.value) {
      scrollerRef.value.scrollLeft = scrollLeft;
      scrollerRef.value.scrollTop = scrollTop;
    }
  };

  const scrollBy = (deltaX: number, deltaY: number) => {
    const { scrollLeft, scrollTop } = scrollState.value;
    const coord = coordInstance.value;
    const newLeft = Math.max(0, Math.min(coord.totalWidth - coord.containerWidth, scrollLeft + deltaX));
    const newTop = Math.max(0, Math.min(coord.totalHeight - coord.containerHeight, scrollTop + deltaY));
    scrollTo(newLeft, newTop);
  };

  const onScroll = (e: Event) => {
    const el = e.target as HTMLDivElement;
    scrollState.value = {
      scrollLeft: el.scrollLeft,
      scrollTop: el.scrollTop,
      isScrolling: true,
    };
  };

  const onWheel = (e: WheelEvent) => {
    e.preventDefault();
    const [dx, dy] = getWheelDelta({ event: e });
    scrollBy(dx, dy);
  };

  return { scrollState, scrollerRef, scrollTo, scrollBy, onScroll, onWheel };
};
