// Type definitions for RenderLayer props
// Used by renderers/layout-renderer/interface.ts
import type { IGridTheme } from './configs';
import type {
  IGridColumn,
  IScrollState,
  IMouseState,
  IDragState,
  IColumnResizeState,
  IColumnFreezeState,
  IActiveCellBound,
  ICellItem,
  ICellPosition,
  ILinearRow,
  IRowControlItem,
  ICell,
  ICollaborator,
  IGroupCollection,
  IColumnStatistics,
} from './interface';
import type { CoordinateManager, ImageManager, SpriteManager, CombinedSelection } from './managers';
import type { IVisibleRegion } from './composables/useVisibleRegion';

export interface IRenderLayerProps {
  // Layout
  theme: IGridTheme;
  width: number;
  height: number;
  columns: IGridColumn[];
  columnHeaderHeight: number;

  // Data
  getCellContent: (cell: ICellItem) => ICell;
  getLinearRow: (index: number) => ILinearRow;
  rowControls: IRowControlItem[];
  commentCountMap?: Record<number, number>;
  columnStatistics?: IColumnStatistics | null;
  groupCollection?: IGroupCollection | null;

  // Managers
  imageManager: ImageManager;
  spriteManager: SpriteManager;
  coordInstance: CoordinateManager;

  // Scroll
  scrollState: IScrollState;

  // Interaction state
  mouseState: IMouseState;
  dragState: IDragState;
  columnResizeState: IColumnResizeState;
  columnFreezeState: IColumnFreezeState;
  selection: CombinedSelection;
  isSelecting: boolean;
  activeCell: ICellItem | null;
  activeCellBound: IActiveCellBound | null;
  hoverCellPosition: ICellPosition | null;
  hoveredColumnResizeIndex: number;
  forceRenderFlag: string;

  // Visible region
  visibleRegion: IVisibleRegion;

  // Feature flags
  isEditing?: boolean;
  isFilling?: boolean;
  isFillEnabled?: boolean;
  isInteracting?: boolean;
  isMultiSelectionEnable?: boolean;
  isColumnFreezable?: boolean;
  isRowAppendEnable?: boolean;
  isColumnAppendEnable?: boolean;
  rowIndexVisible?: boolean;

  // Collaboration
  collaborators?: ICollaborator[];
  searchCursor?: ICellItem | null;
  searchHitIndex?: number;
}
