import { ref, shallowRef } from 'vue';
import type { Ref } from 'vue';
import { CombinedSelection } from '../managers';
import { SelectionRegionType, RegionType } from '../interface';
import type { ICellItem, ILinearRow, IMouseState, IRange } from '../interface';
import type { CoordinateManager } from '../managers';

interface IUseSelectionProps {
  coordInstance: Ref<CoordinateManager>;
  getLinearRow: (index: number) => ILinearRow;
  onSelectionChanged?: (selection: CombinedSelection) => void;
}

export const useSelection = (props: IUseSelectionProps) => {
  const { coordInstance, getLinearRow, onSelectionChanged } = props;
  const isSelecting = ref(false);
  const selection = shallowRef<CombinedSelection>(new CombinedSelection());
  const activeCell = shallowRef<ICellItem | null>(null);
  const prevSelectedRowIndex = ref<number | null>(null);

  const setActiveCell = (cell: ICellItem | null) => {
    activeCell.value = cell;
  };

  const updateSelection = (newSel: CombinedSelection) => {
    selection.value = newSel;
    onSelectionChanged?.(newSel);
  };

  const onCellClick = (mouseState: IMouseState, event: MouseEvent) => {
    const { rowIndex, columnIndex, type } = mouseState;
    if (type === RegionType.Cell || type === RegionType.ActiveCell) {
      setActiveCell([columnIndex, rowIndex]);
      if (event.shiftKey && activeCell.value) {
        const newSel = selection.value.set(SelectionRegionType.Cells, [
          activeCell.value,
          [columnIndex, rowIndex],
        ]);
        updateSelection(newSel);
      } else {
        const newSel = selection.value.set(SelectionRegionType.Cells, [
          [columnIndex, rowIndex],
          [columnIndex, rowIndex],
        ]);
        updateSelection(newSel);
      }
    } else if (type === RegionType.RowHeader || type === RegionType.RowHeaderCheckbox) {
      const newSel = selection.value.set(SelectionRegionType.Rows, [[rowIndex, rowIndex]]);
      updateSelection(newSel);
    } else if (type === RegionType.ColumnHeader) {
      const newSel = selection.value.set(SelectionRegionType.Columns, [[columnIndex, columnIndex]]);
      updateSelection(newSel);
    }
  };

  const clearSelection = () => {
    updateSelection(new CombinedSelection());
    setActiveCell(null);
  };

  return { isSelecting, selection, activeCell, setActiveCell, onCellClick, clearSelection, updateSelection };
};
