import type { IRange } from '../../interface';
import { SelectionRegionType } from '../../interface';
import { flatRanges, isPointInsideRectangle, isRangeWithinRanges, mixRanges, serializedRanges } from '../../utils';

export class CombinedSelection {
  public type: SelectionRegionType;
  public ranges: IRange[];

  constructor(type: SelectionRegionType = SelectionRegionType.None, ranges: IRange[] = []) {
    this.type = type;
    this.ranges = ranges;
  }

  public get isColumnSelection() { return this.type === SelectionRegionType.Columns; }
  public get isRowSelection() { return this.type === SelectionRegionType.Rows; }
  public get isCellSelection() { return this.type === SelectionRegionType.Cells; }
  public get isNoneSelection() { return this.type === SelectionRegionType.None; }

  public reset(): CombinedSelection { return emptySelection; }

  public set(type: SelectionRegionType, ranges: IRange[]): CombinedSelection {
    if (!Array.isArray(ranges)) throw Error('Ranges of the selection should be an array type!');
    if (type === SelectionRegionType.Cells && ranges.length < 2)
      throw Error('Ranges of type cells should have a length greater than 2!');
    if ([SelectionRegionType.Columns, SelectionRegionType.Rows].includes(type) && !ranges.length)
      throw Error('Ranges of type columns or rows should have a length greater than 1!');
    return new CombinedSelection(type, ranges);
  }

  public setRanges(ranges: IRange[]): CombinedSelection {
    return new CombinedSelection(this.type, ranges);
  }

  public includes(range: IRange): boolean {
    return isRangeWithinRanges(range, this.ranges);
  }

  public isPointInSelection(point: [number, number]): boolean {
    if (this.isCellSelection) {
      const [start, end] = this.ranges;
      return isPointInsideRectangle(point, [start[0], start[1]], [end[0], end[1]]);
    }
    if (this.isRowSelection) return this.includes([point[1], point[1]]);
    if (this.isColumnSelection) return this.includes([point[0], point[0]]);
    return false;
  }

  public expand(range: IRange): CombinedSelection {
    switch (this.type) {
      case SelectionRegionType.Rows:
      case SelectionRegionType.Columns:
        return new CombinedSelection(this.type, [this.ranges[0], range]);
      case SelectionRegionType.Cells:
        return new CombinedSelection(this.type, [this.ranges[0], range]);
      default:
        return emptySelection;
    }
  }

  public flatten(): number[] {
    const [start, end] = this.ranges;
    if (this.isCellSelection) return [...start, ...end];
    return flatRanges(this.ranges);
  }

  public serialize(): IRange[] {
    switch (this.type) {
      case SelectionRegionType.Rows:
      case SelectionRegionType.Columns:
        return serializedRanges(this.ranges);
      case SelectionRegionType.Cells: {
        const [start, end] = this.ranges;
        return [
          [Math.min(start[0], end[0]), Math.min(start[1], end[1])],
          [Math.max(start[0], end[0]), Math.max(start[1], end[1])],
        ];
      }
      default:
        return [];
    }
  }

  public merge(range: IRange): CombinedSelection {
    if (this.isNoneSelection) return emptySelection;
    const newRanges = mixRanges(this.ranges, range);
    if (!newRanges.length) return emptySelection;
    return new CombinedSelection(this.type, newRanges);
  }
}

export const emptySelection = new CombinedSelection();
