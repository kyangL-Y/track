import type { IIndicesMap, ICoordinate, ICellMetaData, ICellMetaDataMap } from './interface';
import { ItemType } from './interface';

export class CoordinateManager implements ICoordinate {
  protected defaultRowHeight: number;
  protected defaultColumnWidth: number;
  public pureRowCount: number;
  public rowCount: number;
  public columnCount: number;
  private _containerWidth: number;
  private _containerHeight: number;
  public rowHeightMap: IIndicesMap = {};
  public columnWidthMap: IIndicesMap = {};
  public rowInitSize: number;
  public columnInitSize: number;
  public lastRowIndex = -1;
  public lastColumnIndex = -1;
  public rowMetaDataMap: ICellMetaDataMap = {};
  public columnMetaDataMap: ICellMetaDataMap = {};
  private _freezeColumnCount: number;

  constructor({
    rowHeight,
    columnWidth,
    rowCount,
    pureRowCount,
    columnCount,
    containerWidth,
    containerHeight,
    rowInitSize = 0,
    columnInitSize = 0,
    rowHeightMap = {},
    columnWidthMap = {},
    freezeColumnCount = 0,
  }: ICoordinate) {
    this.defaultRowHeight = rowHeight;
    this.defaultColumnWidth = columnWidth;
    this.rowCount = rowCount;
    this.pureRowCount = pureRowCount;
    this.columnCount = columnCount;
    this.rowInitSize = rowInitSize;
    this.columnInitSize = columnInitSize;
    this._containerWidth = containerWidth;
    this._containerHeight = containerHeight;
    this.rowHeightMap = rowHeightMap;
    this.columnWidthMap = columnWidthMap;
    this._freezeColumnCount = this.normalizeFreezeColumnCount(freezeColumnCount);
  }

  public get freezeRegionWidth() {
    return this.getColumnOffset(this._freezeColumnCount);
  }

  public get freezeColumnCount() {
    return this._freezeColumnCount;
  }

  public set freezeColumnCount(count: number) {
    this._freezeColumnCount = this.normalizeFreezeColumnCount(count);
  }

  public get containerWidth() {
    return this._containerWidth;
  }

  public set containerWidth(width: number) {
    this._containerWidth = width;
  }

  public get containerHeight() {
    return this._containerHeight;
  }

  public set containerHeight(height: number) {
    this._containerHeight = height;
  }

  public get columnWidth() {
    return this.defaultColumnWidth;
  }

  public set columnWidth(width: number) {
    this.defaultColumnWidth = width;
  }

  public get rowHeight() {
    return this.defaultRowHeight;
  }

  public set rowHeight(height: number) {
    this.defaultRowHeight = height;
  }

  public get totalWidth() {
    const { offset, size } = this.getCellMetaData(this.columnCount - 1, ItemType.Column);
    return offset + size;
  }

  public get totalHeight() {
    const { offset, size } = this.getCellMetaData(this.rowCount - 1, ItemType.Row);
    return offset + size;
  }

  public getRowHeight(index: number) {
    return this.rowHeightMap[index] ?? this.defaultRowHeight;
  }

  public getColumnWidth(index: number) {
    return this.columnWidthMap[index] ?? this.defaultColumnWidth;
  }

  private normalizeFreezeColumnCount(count: number) {
    const normalized = Number.isFinite(count) ? Math.floor(count) : 0;
    return Math.max(0, Math.min(normalized, this.columnCount));
  }

  protected getCellMetaData(index: number, itemType: ItemType): ICellMetaData {
    let cellMetadataMap: ICellMetaDataMap;
    let itemSize: number;
    let lastMeasuredIndex: number;

    const isColumnType = itemType === ItemType.Column;
    if (isColumnType) {
      cellMetadataMap = this.columnMetaDataMap;
      lastMeasuredIndex = this.lastColumnIndex;
      itemSize = this.getColumnWidth(index);
    } else {
      cellMetadataMap = this.rowMetaDataMap;
      lastMeasuredIndex = this.lastRowIndex;
      itemSize = this.getRowHeight(index);
    }

    if (index > lastMeasuredIndex) {
      let offset = 0;
      if (lastMeasuredIndex >= 0 && cellMetadataMap[lastMeasuredIndex] != null) {
        const lastMeasuredItem = cellMetadataMap[lastMeasuredIndex];
        offset = lastMeasuredItem.offset + lastMeasuredItem.size;
      } else {
        offset = isColumnType ? this.columnInitSize : this.rowInitSize;
      }
      for (let i = lastMeasuredIndex + 1; i <= index; i++) {
        const size = isColumnType ? this.getColumnWidth(i) : this.getRowHeight(i);
        cellMetadataMap[i] = { offset, size };
        offset += size;
      }
      if (isColumnType) {
        this.lastColumnIndex = index;
      } else {
        this.lastRowIndex = index;
      }
    }
    return cellMetadataMap[index];
  }

  private findNearestCellIndexBinary(
    offset: number,
    low: number,
    high: number,
    itemType: ItemType
  ): number {
    while (low <= high) {
      const mid = low + Math.floor((high - low) / 2);
      const midOffset = this.getCellMetaData(mid, itemType).offset;
      if (midOffset === offset) return mid;
      if (midOffset < offset) low = mid + 1;
      else high = mid - 1;
    }
    return Math.max(0, low - 1);
  }

  private findNearestCellIndexLinear(
    index: number,
    offset: number,
    itemType: ItemType
  ): number {
    const itemCount = itemType === ItemType.Column ? this.columnCount : this.rowCount;
    while (index < itemCount - 1) {
      const item = this.getCellMetaData(index, itemType);
      if (item.offset + item.size > offset) break;
      index++;
    }
    return index;
  }

  private findNearestCellIndex(offset: number, itemType: ItemType): number {
    const isColumnType = itemType === ItemType.Column;
    const lastIndex = isColumnType ? this.lastColumnIndex : this.lastRowIndex;
    const itemMetadataMap = isColumnType ? this.columnMetaDataMap : this.rowMetaDataMap;
    if (lastIndex > 0 && itemMetadataMap[lastIndex] == null) {
      console.warn('lastIndex is not found in itemMetadataMap', lastIndex, itemMetadataMap);
    }
    const lastMeasuredItemOffset = lastIndex > 0 ? itemMetadataMap[lastIndex]?.offset ?? 0 : 0;
    if (lastMeasuredItemOffset >= offset) {
      return this.findNearestCellIndexBinary(offset, 0, lastIndex, itemType);
    }
    return this.findNearestCellIndexLinear(Math.max(0, lastIndex), offset, itemType);
  }

  public getRowStartIndex(scrollTop: number) {
    return this.findNearestCellIndex(scrollTop, ItemType.Row);
  }

  public getRowStopIndex(startIndex: number, scrollTop: number) {
    const itemMetadata = this.getCellMetaData(startIndex, ItemType.Row);
    const maxOffset = scrollTop + this._containerHeight;
    let offset = itemMetadata.offset + itemMetadata.size;
    let stopIndex = startIndex;
    while (stopIndex < this.rowCount - 1 && offset < maxOffset) {
      stopIndex++;
      offset += this.getCellMetaData(stopIndex, ItemType.Row).size;
    }
    return stopIndex;
  }

  public getColumnStartIndex(scrollLeft: number) {
    return this.findNearestCellIndex(scrollLeft, ItemType.Column);
  }

  public getColumnStopIndex(startIndex: number, scrollLeft: number) {
    const itemMetadata = this.getCellMetaData(startIndex, ItemType.Column);
    const maxOffset = scrollLeft + this._containerWidth;
    let offset = itemMetadata.offset + itemMetadata.size;
    let stopIndex = startIndex;
    while (stopIndex < this.columnCount - 1 && offset < maxOffset) {
      stopIndex++;
      offset += this.getCellMetaData(stopIndex, ItemType.Column).size;
    }
    return stopIndex;
  }

  public getRowOffset(rowIndex: number) {
    return this.getCellMetaData(rowIndex, ItemType.Row).offset;
  }

  public getColumnOffset(columnIndex: number) {
    return this.getCellMetaData(columnIndex, ItemType.Column).offset;
  }

  public getColumnRelativeOffset(columnIndex: number, scrollLeft: number) {
    const x = this.getColumnOffset(columnIndex);
    return columnIndex < this._freezeColumnCount ? x : x - scrollLeft;
  }

  public refreshColumnDimensions({
    columnCount,
    columnInitSize = 0,
    columnWidthMap = {},
  }: Pick<ICoordinate, 'columnCount' | 'columnInitSize' | 'columnWidthMap'>) {
    this.columnCount = columnCount;
    this.columnInitSize = columnInitSize;
    this.columnWidthMap = columnWidthMap;
    this.lastColumnIndex = -1;
  }
}
