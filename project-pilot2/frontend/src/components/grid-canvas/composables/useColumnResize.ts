import { ref } from 'vue';
import type { Ref } from 'vue';
import type { IGridColumn, IMouseState } from '../interface';
import { RegionType } from '../interface';
import type { CoordinateManager } from '../managers';

export interface IColumnResizeState {
  columnIndex: number;
  startX: number;
  startWidth: number;
}

export const useColumnResize = (
  coordInstance: Ref<CoordinateManager>,
  columns: Ref<IGridColumn[]>,
  onColumnResize?: (columnIndex: number, width: number) => void
) => {
  const isResizing = ref(false);
  const resizeState = ref<IColumnResizeState | null>(null);

  const onColumnResizeStart = (mouseState: IMouseState, event: MouseEvent) => {
    const { columnIndex, type } = mouseState;
    if (type !== RegionType.ColumnHeaderResize) return;
    const col = columns.value[columnIndex];
    if (!col) return;
    const currentWidth = coordInstance.value.getColumnWidth(columnIndex);
    isResizing.value = true;
    resizeState.value = {
      columnIndex,
      startX: event.clientX,
      startWidth: currentWidth,
    };
  };

  const onColumnResizeMove = (event: MouseEvent) => {
    if (!isResizing.value || !resizeState.value) return;
    const { columnIndex, startX, startWidth } = resizeState.value;
    const delta = event.clientX - startX;
    const newWidth = Math.max(40, startWidth + delta);
    onColumnResize?.(columnIndex, newWidth);
  };

  const onColumnResizeEnd = () => {
    isResizing.value = false;
    resizeState.value = null;
  };

  return { isResizing, resizeState, onColumnResizeStart, onColumnResizeMove, onColumnResizeEnd };
};
