import type { Ref } from 'vue';
import type { ICellItem } from '../interface';
import type { CombinedSelection } from '../managers';
import type { CoordinateManager } from '../managers';

interface IUseKeyboardProps {
  coordInstance: Ref<CoordinateManager>;
  selection: Ref<CombinedSelection>;
  activeCell: Ref<ICellItem | null>;
  setActiveCell: (cell: ICellItem | null) => void;
  updateSelection: (sel: CombinedSelection) => void;
  scrollBy: (dx: number, dy: number) => void;
  onCellEditing?: (cell: ICellItem) => void;
}

export const useKeyboard = (props: IUseKeyboardProps) => {
  const { coordInstance, selection, activeCell, setActiveCell, updateSelection, scrollBy, onCellEditing } = props;

  const moveActiveCell = (dr: number, dc: number) => {
    const cell = activeCell.value;
    if (!cell) return;
    const coord = coordInstance.value;
    const [col, row] = cell;
    const newCol = Math.max(0, Math.min(coord.columnCount - 1, col + dc));
    const newRow = Math.max(0, Math.min(coord.rowCount - 1, row + dr));
    const newCell: ICellItem = [newCol, newRow];
    setActiveCell(newCell);
    const { SelectionRegionType } = await import('../interface');
    const newSel = selection.value.set(SelectionRegionType.Cells, [newCell, newCell]);
    updateSelection(newSel);
    // Scroll to make the cell visible
    const cellX = coord.getColumnOffset(newCol);
    const cellY = coord.getRowOffset(newRow);
    const cellW = coord.getColumnWidth(newCol);
    const cellH = coord.rowHeight;
    const { scrollLeft, scrollTop } = (scrollBy as any).__scrollState?.value ?? { scrollLeft: 0, scrollTop: 0 };
    if (cellX < scrollLeft) scrollBy(cellX - scrollLeft, 0);
    else if (cellX + cellW > scrollLeft + coord.containerWidth) scrollBy(cellX + cellW - scrollLeft - coord.containerWidth, 0);
    if (cellY < scrollTop) scrollBy(0, cellY - scrollTop);
    else if (cellY + cellH > scrollTop + coord.containerHeight) scrollBy(0, cellY + cellH - scrollTop - coord.containerHeight);
  };

  const onKeyDown = (e: KeyboardEvent) => {
    const cell = activeCell.value;
    switch (e.key) {
      case 'ArrowUp':    e.preventDefault(); moveActiveCell(-1, 0); break;
      case 'ArrowDown':  e.preventDefault(); moveActiveCell(1, 0);  break;
      case 'ArrowLeft':  e.preventDefault(); moveActiveCell(0, -1); break;
      case 'ArrowRight': e.preventDefault(); moveActiveCell(0, 1);  break;
      case 'Tab':
        e.preventDefault();
        moveActiveCell(0, e.shiftKey ? -1 : 1);
        break;
      case 'Enter':
        e.preventDefault();
        if (cell) onCellEditing?.(cell);
        else moveActiveCell(1, 0);
        break;
      case 'Escape':
        setActiveCell(null);
        break;
    }
  };

  return { onKeyDown };
};
