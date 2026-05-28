export * from './interface';
export * from './textCellRenderer';
export * from './numberCellRenderer';
export * from './booleanCellRenderer';
export * from './ratingCellRenderer';
export * from './selectCellRenderer';
export * from './imageCellRenderer';
export * from './linkCellRenderer';
export * from './userCellRenderer';

import { textCellRenderer } from './textCellRenderer';
import { numberCellRenderer } from './numberCellRenderer';
import { booleanCellRenderer } from './booleanCellRenderer';
import { ratingCellRenderer } from './ratingCellRenderer';
import { selectCellRenderer } from './selectCellRenderer';
import { imageCellRenderer } from './imageCellRenderer';
import { linkCellRenderer } from './linkCellRenderer';
import { userCellRenderer } from './userCellRenderer';
import { CellType } from './interface';
import type { IInternalCellRenderer, ICell } from './interface';

const cellRenderers: Partial<Record<CellType, IInternalCellRenderer<ICell>>> = {
  [CellType.Text]: textCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.Number]: numberCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.Boolean]: booleanCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.Rating]: ratingCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.Select]: selectCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.Image]: imageCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.Link]: linkCellRenderer as IInternalCellRenderer<ICell>,
  [CellType.User]: userCellRenderer as IInternalCellRenderer<ICell>,
};

export const getCellRenderer = (type: CellType): IInternalCellRenderer<ICell> | undefined => {
  return cellRenderers[type];
};
