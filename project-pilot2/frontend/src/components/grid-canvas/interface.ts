// ============================================================
// Grid Canvas — Interface Types
// Ported from teable/packages/sdk/src/components/grid/interface.ts
// React 依赖已全部移除
// ============================================================

import type { IGridTheme } from './configs/gridTheme';
import type { ICell } from './renderers/cell-renderer/interface';
export * from './renderers/cell-renderer/interface';

export interface IScrollState {
  scrollTop: number;
  scrollLeft: number;
  isScrolling: boolean;
}

export interface IPosition {
  x: number;
  y: number;
}

export interface IRegionPosition extends IPosition {
  rowIndex: number;
  columnIndex: number;
}

export interface IRectangle {
  x: number;
  y: number;
  width: number;
  height: number;
}

export enum SelectionRegionType {
  Rows = 'Rows',
  Columns = 'Columns',
  Cells = 'Cells',
  None = 'None',
}

export enum RegionType {
  Cell = 'Cell',
  ActiveCell = 'ActiveCell',
  CellValue = 'CellValue',
  AppendRow = 'AppendRow',
  AppendColumn = 'AppendColumn',
  ColumnHeader = 'ColumnHeader',
  GroupStatistic = 'GroupStatistic',
  ColumnStatistic = 'ColumnStatistic',
  ColumnHeaderMenu = 'ColumnHeaderMenu',
  ColumnPrimaryIcon = 'ColumnPrimaryIcon',
  ColumnDescription = 'ColumnDescription',
  ColumnResizeHandler = 'ColumnResizeHandler',
  ColumnFreezeHandler = 'ColumnFreezeHandler',
  RowHeaderDragHandler = 'RowHeaderDragHandler',
  RowHeaderExpandHandler = 'RowHeaderExpandHandler',
  RowHeaderCheckbox = 'RowHeaderCheckbox',
  RowGroupControl = 'RowGroupControl',
  RowGroupHeader = 'RowGroupHeader',
  RowCountLabel = 'RowCountLabel',
  RowHeader = 'RowHeader',
  AllCheckbox = 'AllCheckbox',
  FillHandler = 'FillHandler',
  Blank = 'Blank',
  None = 'None',
}

export enum DragRegionType {
  Rows = 'Rows',
  Columns = 'Columns',
  None = 'None',
}

export enum LinearRowType {
  Row = 'Row',
  GroupHeader = 'GroupHeader',
}

export enum RowControlType {
  Drag = 'Drag',
  Expand = 'Expand',
  Checkbox = 'Checkbox',
}

export enum SelectableType {
  All = 'All',
  Row = 'Row',
  Cell = 'Cell',
  Column = 'Column',
  None = 'None',
}

export enum DraggableType {
  All = 'All',
  Row = 'Row',
  Column = 'Column',
  None = 'None',
}

export type IRange = [number, number];

export type ICellItem = [number, number]; // [columnIndex, rowIndex]

export interface IGridColumn {
  id?: string;
  name: string;
  width?: number;
  minWidth?: number;
  maxWidth?: number;
  icon?: string;
  isPrimary?: boolean;
  hasMenu?: boolean;
  description?: string;
  customTheme?: Partial<IGridTheme>;
}

export interface IRowControlItem {
  type: RowControlType;
  icon?: string;
  size?: number;
}

export interface ILinearRow {
  type: LinearRowType;
  realIndex: number;
  displayIndex: number;
  depth?: number;
  id?: string;
  value?: unknown;
  isCollapsed?: boolean;
}

export interface ICollaborator {
  activeCell: ICellItem;
  userId: string;
  user: {
    id: string;
    name: string;
    avatar?: string;
  };
  borderColor: string;
}

export interface IGroupPoint {
  id: string;
  depth: number;
  value: unknown;
  isCollapsed: boolean;
  rowIndex: number;
  count: number;
}

export interface IGroupCollection {
  groupPoints: IGroupPoint[];
}

export interface IColumnStatistics {
  [columnId: string]: {
    total?: number;
    count?: number;
    label?: string;
    value?: string | number;
  };
}

export interface IColumnLoading {
  columnIndex: number;
  loading: boolean;
}

export interface ICellError {
  columnIndex: number;
  rowIndex: number;
  message: string;
}

export interface IMouseState extends IPosition {
  rowIndex: number;
  columnIndex: number;
  type: RegionType;
  isOutOfBounds: boolean;
}

export interface IDragState {
  type: DragRegionType;
  ranges: IRange[];
  delta: number;
  isDragging: boolean;
}

export interface IColumnResizeState {
  columnIndex: number;
  width: number;
  x: number;
}

export interface IColumnFreezeState {
  sourceIndex: number;
  targetIndex: number;
  isFreezing: boolean;
}

export interface ICellPosition {
  x: number;
  y: number;
}

export interface IActiveCellBound {
  x: number;
  y: number;
  width: number;
  height: number;
  scrollTop?: number;
  scrollLeft?: number;
  totalHeight?: number;
}
