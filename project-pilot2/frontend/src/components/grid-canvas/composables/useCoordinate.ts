import { shallowRef, watch } from 'vue';
import type { Ref } from 'vue';
import { CoordinateManager } from '../managers';
import type { IGridColumn } from '../interface';
import { GRID_DEFAULT } from '../configs';

interface IUseCoordinateProps {
  columns: Ref<IGridColumn[]>;
  rowCount: Ref<number>;
  pureRowCount: Ref<number>;
  containerWidth: Ref<number>;
  containerHeight: Ref<number>;
  rowHeight?: Ref<number>;
  columnHeaderHeight?: Ref<number>;
  freezeColumnCount?: Ref<number>;
}

const buildCoord = (props: IUseCoordinateProps) =>
  new CoordinateManager({
    rowHeight: props.rowHeight?.value ?? GRID_DEFAULT.rowHeight,
    columnWidth: GRID_DEFAULT.columnWidth,
    rowCount: props.rowCount.value,
    pureRowCount: props.pureRowCount.value,
    columnCount: props.columns.value.length,
    containerWidth: props.containerWidth.value,
    containerHeight: props.containerHeight.value,
    columnInitSize: GRID_DEFAULT.rowHeadWidth,
    rowInitSize: props.columnHeaderHeight?.value ?? GRID_DEFAULT.columnHeadHeight,
    freezeColumnCount: props.freezeColumnCount?.value ?? 1,
    columnWidthMap: Object.fromEntries(
      props.columns.value.map((col, i) => [i, col.width ?? GRID_DEFAULT.columnWidth])
    ),
  });

export const useCoordinate = (props: IUseCoordinateProps) => {
  const coordInstance = shallowRef<CoordinateManager>(buildCoord(props));

  watch(
    [props.columns, props.rowCount, props.containerWidth, props.containerHeight],
    () => { coordInstance.value = buildCoord(props); },
    { deep: false }
  );

  return { coordInstance };
};
