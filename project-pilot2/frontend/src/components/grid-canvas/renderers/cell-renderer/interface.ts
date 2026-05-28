import type { IGridTheme } from '../../configs';
import type { IActiveCellBound, ICellPosition, IRectangle } from '../../interface';
import type { ImageManager } from '../../managers/image-manager/ImageManager';
import type { SpriteManager } from '../../managers/sprite-manager/SpriteManager';

export enum CellType {
  Text = 'Text',
  Link = 'Link',
  Number = 'Number',
  Select = 'Select',
  Image = 'Image',
  Chart = 'Chart',
  Rating = 'Rating',
  User = 'User',
  Boolean = 'Boolean',
  Loading = 'Loading',
  Button = 'Button',
}

export enum EditorType {
  Text = 'Text',
  Number = 'Number',
  Select = 'Select',
  Custom = 'Custom',
}

export interface IBaseCell {
  id?: string;
  readonly?: boolean;
  cursor?: string;
  contentAlign?: 'left' | 'right' | 'center';
  lastUpdated?: string;
  customTheme?: Partial<IGridTheme>;
  locked?: boolean;
  hidden?: boolean;
}

export interface IEditableCell extends IBaseCell {
  editorWidth?: number;
}

export interface ILoadingCell extends IBaseCell {
  type: CellType.Loading;
}

export interface ITextCell extends IEditableCell {
  type: CellType.Text;
  data: string;
  displayData: string;
  isWrap?: boolean;
}

export interface ILinkCell extends IEditableCell {
  type: CellType.Link;
  data: string[];
  displayData: string;
  onClick?: (value: string) => void;
}

export enum NumberDisplayType {
  Ring = 'ring',
  Bar = 'bar',
}

export interface INumberShowAs {
  type: NumberDisplayType;
  color: string;
  maxValue: number;
  showValue: boolean;
}

export interface INumberCell extends IEditableCell {
  type: CellType.Number;
  data: number | null | undefined;
  displayData: string | string[];
  showAs?: INumberShowAs;
}

export enum ChartType {
  Bar = 'bar',
  Line = 'line',
}

export interface IChartCell extends IEditableCell {
  type: CellType.Chart;
  data: number[];
  displayData: string[];
  chartType?: ChartType;
  color?: string;
}

export interface IBooleanCell extends IEditableCell {
  type: CellType.Boolean;
  data: boolean;
  isMultiple?: boolean;
}

export interface IRatingCell extends IEditableCell {
  type: CellType.Rating;
  data: number;
  icon: string;
  color: string;
  max: number;
}

export interface ISelectChoice {
  id: string;
  name: string;
  color?: string;
  backgroundColor?: string;
}

export interface ISelectChoiceSorted {
  id: string;
  name: string;
  [key: string]: unknown;
}

export interface ISelectCell extends IEditableCell {
  type: CellType.Select;
  data: (string | { title: string; id: string })[];
  displayData: string[];
  choiceMap?: Record<string, ISelectChoice>;
  choiceSorted?: ISelectChoiceSorted[];
  isMultiple?: boolean;
}

export interface IUserInfo {
  id: string;
  name: string;
  email?: string;
  avatar?: string | null;
}

export interface IUserCell extends IEditableCell {
  type: CellType.User;
  data: IUserInfo[];
  displayData: string[];
}

export interface IImageCell extends IEditableCell {
  type: CellType.Image;
  data: string[];
  displayData: string[];
}

export interface IButtonCell extends IBaseCell {
  type: CellType.Button;
  data: unknown;
  displayData: string;
  onClick?: (cell: ICellRenderProps) => void;
}

export type ICell =
  | ITextCell
  | ILinkCell
  | INumberCell
  | ISelectCell
  | IImageCell
  | IChartCell
  | IRatingCell
  | IUserCell
  | IBooleanCell
  | ILoadingCell
  | IButtonCell;

export type IInnerCell = ICell;

export interface ICellRenderProps {
  ctx: CanvasRenderingContext2D;
  theme: IGridTheme;
  cell: ICell;
  rect: IRectangle;
  imageManager?: ImageManager;
  spriteManager?: SpriteManager;
  isActive?: boolean;
  isHover?: boolean;
  activeCellBound?: IActiveCellBound | null;
  cellPosition?: ICellPosition;
}

export interface ICellRenderer<T extends ICell = ICell> {
  type: CellType;
  needsHoverPosition?: boolean;
  needsHoverWhenActive?: boolean;
  draw(props: ICellRenderProps, cell: T): void;
  measureHeight?(cell: T, width: number): number | undefined;
  onClick?(props: ICellRenderProps, cell: T): void;
}
