/**
 * CoordinateManager.js
 * Ported from Teable CoordinateManager.ts (TypeScript → JavaScript)
 * Manages row/column offsets, sizes, and virtual scroll index calculations.
 */

const ItemType = {
  Row: 'row',
  Column: 'column',
}

export class CoordinateManager {
  constructor({
    rowHeight = 34,
    columnWidth = 150,
    rowCount = 0,
    pureRowCount = 0,
    columnCount = 0,
    containerWidth = 800,
    containerHeight = 600,
    rowInitSize = 0,
    columnInitSize = 80,
    rowHeightMap = {},
    columnWidthMap = {},
    freezeColumnCount = 0,
  } = {}) {
    this.defaultRowHeight = rowHeight
    this.defaultColumnWidth = columnWidth
    this.rowCount = rowCount
    this.pureRowCount = pureRowCount
    this.columnCount = columnCount
    this.rowInitSize = rowInitSize
    this.columnInitSize = columnInitSize
    this._containerWidth = containerWidth
    this._containerHeight = containerHeight
    this.rowHeightMap = { ...rowHeightMap }
    this.columnWidthMap = { ...columnWidthMap }
    this._freezeColumnCount = this._normalizeFreezeColumnCount(freezeColumnCount)

    // Memoization caches
    this.lastRowIndex = -1
    this.lastColumnIndex = -1
    this.rowMetaDataMap = {}
    this.columnMetaDataMap = {}
  }

  // ── Getters / Setters ──────────────────────────────────────────────────────

  get freezeRegionWidth() {
    return this.getColumnOffset(this._freezeColumnCount)
  }

  get freezeColumnCount() {
    return this._freezeColumnCount
  }

  set freezeColumnCount(count) {
    this._freezeColumnCount = this._normalizeFreezeColumnCount(count)
    this._invalidateColumnCache()
  }

  get containerWidth() {
    return this._containerWidth
  }

  set containerWidth(width) {
    this._containerWidth = width
  }

  get containerHeight() {
    return this._containerHeight
  }

  set containerHeight(height) {
    this._containerHeight = height
  }

  get columnWidth() {
    return this.defaultColumnWidth
  }

  set columnWidth(width) {
    this.defaultColumnWidth = width
    this._invalidateColumnCache()
  }

  get rowHeight() {
    return this.defaultRowHeight
  }

  set rowHeight(height) {
    this.defaultRowHeight = height
    this._invalidateRowCache()
  }

  get totalWidth() {
    if (this.columnCount === 0) return this.columnInitSize
    const { offset, size } = this._getCellMetaData(this.columnCount - 1, ItemType.Column)
    return offset + size
  }

  get totalHeight() {
    if (this.rowCount === 0) return this.rowInitSize
    const { offset, size } = this._getCellMetaData(this.rowCount - 1, ItemType.Row)
    return offset + size
  }

  // ── Public size accessors ──────────────────────────────────────────────────

  getRowHeight(index) {
    return this.rowHeightMap[index] ?? this.defaultRowHeight
  }

  getColumnWidth(index) {
    return this.columnWidthMap[index] ?? this.defaultColumnWidth
  }

  /** Pixel offset of the left edge of column `index` (excludes columnInitSize). */
  getColumnOffset(index) {
    if (index <= 0) return this.columnInitSize
    const { offset } = this._getCellMetaData(index - 1, ItemType.Column)
    return offset + this.getColumnWidth(index - 1)
  }

  /** Pixel offset of the top edge of row `index` (excludes rowInitSize). */
  getRowOffset(index) {
    if (index <= 0) return this.rowInitSize
    const { offset } = this._getCellMetaData(index - 1, ItemType.Row)
    return offset + this.getRowHeight(index - 1)
  }

  // ── Virtual scroll index helpers ──────────────────────────────────────────

  /**
   * Returns the column index at a given X offset (relative to row header).
   */
  getColumnIndexAtOffset(offsetX) {
    if (this.columnCount === 0) return -1

    // Check frozen columns first
    let accumulatedWidth = 0
    for (let i = 0; i < this._freezeColumnCount; i++) {
      const colWidth = this.getColumnWidth(i)
      if (offsetX < accumulatedWidth + colWidth) {
        return i
      }
      accumulatedWidth += colWidth
    }

    // Check scrollable columns
    for (let i = this._freezeColumnCount; i < this.columnCount; i++) {
      const colOffset = this.getColumnOffset(i) - this.columnInitSize
      const colWidth = this.getColumnWidth(i)
      if (offsetX >= colOffset && offsetX < colOffset + colWidth) {
        return i
      }
    }

    return -1 // Not found
  }

  /**
   * Returns the row index at a given Y offset (relative to column header).
   */
  getRowIndexAtOffset(offsetY) {
    if (this.rowCount === 0) return -1

    for (let i = 0; i < this.rowCount; i++) {
      const rowOffset = this.getRowOffset(i) - this.rowInitSize
      const rowHeight = this.getRowHeight(i)
      if (offsetY >= rowOffset && offsetY < rowOffset + rowHeight) {
        return i
      }
    }

    return -1 // Not found
  }

  /**
   * Returns the first visible column index given a scrollLeft offset.
   * Uses exponential search + binary search (same as Teable source).
   */
  getColumnStartIndex(scrollLeft) {
    if (this.columnCount === 0) return 0
    // Start search after frozen columns
    const startAfter = this._freezeColumnCount
    const frozenWidth = this.getColumnOffset(startAfter)
    const targetOffset = frozenWidth + scrollLeft
    return this._findNearestIndexLinear(startAfter, targetOffset, ItemType.Column)
  }

  /**
   * Returns the last visible column index given start index, scrollLeft, and container width.
   */
  getColumnStopIndex(startIndex, scrollLeft, containerWidth) {
    if (this.columnCount === 0) return 0
    const frozenWidth = this.getColumnOffset(this._freezeColumnCount)
    const maxOffset = frozenWidth + scrollLeft + (containerWidth - frozenWidth)
    let index = startIndex
    while (index < this.columnCount - 1) {
      const { offset } = this._getCellMetaData(index, ItemType.Column)
      if (offset + this.getColumnWidth(index) >= maxOffset) break
      index++
    }
    return Math.min(index, this.columnCount - 1)
  }

  /**
   * Returns the first visible row index given a scrollTop offset.
   */
  getRowStartIndex(scrollTop) {
    if (this.rowCount === 0) return 0
    const targetOffset = this.rowInitSize + scrollTop
    return this._findNearestIndexLinear(0, targetOffset, ItemType.Row)
  }

  /**
   * Returns the last visible row index given start index, scrollTop, and container height.
   */
  getRowStopIndex(startIndex, scrollTop, containerHeight) {
    if (this.rowCount === 0) return 0
    const maxOffset = this.rowInitSize + scrollTop + (containerHeight - this.rowInitSize)
    let index = startIndex
    while (index < this.rowCount - 1) {
      const { offset } = this._getCellMetaData(index, ItemType.Row)
      if (offset + this.getRowHeight(index) >= maxOffset) break
      index++
    }
    return Math.min(index, this.rowCount - 1)
  }

  // ── Column / Row width mutation helpers ───────────────────────────────────

  setColumnWidth(index, width) {
    this.columnWidthMap[index] = Math.max(40, width)
    // Invalidate cache for this column and beyond
    if (index <= this.lastColumnIndex) {
      this.lastColumnIndex = index - 1
      // Clear cached metadata from index onwards
      for (let i = index; i <= this.columnCount; i++) {
        delete this.columnMetaDataMap[i]
      }
    }
  }

  setRowHeight(index, height) {
    this.rowHeightMap[index] = Math.max(20, height)
    if (index <= this.lastRowIndex) {
      this.lastRowIndex = index - 1
      for (let i = index; i <= this.rowCount; i++) {
        delete this.rowMetaDataMap[i]
      }
    }
  }

  // ── Hit-testing ───────────────────────────────────────────────────────────

  /**
   * Given pixel coordinates relative to the canvas, return { rowIndex, columnIndex }.
   * Returns -1 for header/frozen row/column areas.
   */
  getCellFromPixel(x, y, scrollLeft, scrollTop) {
    let columnIndex = -1
    let rowIndex = -1

    // Row header / frozen row
    if (y < this.rowInitSize) {
      rowIndex = -1 // header area
    } else {
      const relY = y - this.rowInitSize + scrollTop
      rowIndex = this._findNearestIndexLinear(0, this.rowInitSize + relY, ItemType.Row)
    }

    // Column init area (row number column)
    if (x < this.columnInitSize) {
      columnIndex = -1
    } else if (x < this.getColumnOffset(this._freezeColumnCount)) {
      // Frozen columns — no scroll offset
      columnIndex = this._findNearestIndexLinear(
        0,
        this.columnInitSize + (x - this.columnInitSize),
        ItemType.Column
      )
    } else {
      const relX = x - this.getColumnOffset(this._freezeColumnCount) + scrollLeft
      const frozenWidth = this.getColumnOffset(this._freezeColumnCount)
      columnIndex = this._findNearestIndexLinear(
        this._freezeColumnCount,
        frozenWidth + relX,
        ItemType.Column
      )
    }

    return { rowIndex, columnIndex }
  }

  // ── Private helpers ───────────────────────────────────────────────────────

  _invalidateColumnCache() {
    this.lastColumnIndex = -1
    this.columnMetaDataMap = {}
  }

  _invalidateRowCache() {
    this.lastRowIndex = -1
    this.rowMetaDataMap = {}
  }

  _normalizeFreezeColumnCount(count) {
    const normalized = Number.isFinite(count) ? Math.floor(count) : 0
    return Math.max(0, Math.min(normalized, this.columnCount))
  }

  /** Lazy-computed metadata (offset + size) for an item, caching progressively. */
  _getCellMetaData(index, itemType) {
    const isColumn = itemType === ItemType.Column
    let cellMetadataMap, itemSize, lastMeasuredIndex, initOffset

    if (isColumn) {
      itemSize = this.defaultColumnWidth
      initOffset = this.columnInitSize
      lastMeasuredIndex = this.lastColumnIndex
      cellMetadataMap = this.columnMetaDataMap
    } else {
      itemSize = this.defaultRowHeight
      initOffset = this.rowInitSize
      lastMeasuredIndex = this.lastRowIndex
      cellMetadataMap = this.rowMetaDataMap
    }

    if (index > lastMeasuredIndex) {
      let offset = initOffset
      if (lastMeasuredIndex >= 0 && cellMetadataMap[lastMeasuredIndex]) {
        const prev = cellMetadataMap[lastMeasuredIndex]
        offset = prev.offset + prev.size
      }

      for (let i = lastMeasuredIndex + 1; i <= index; i++) {
        const size = (isColumn ? this.columnWidthMap[i] : this.rowHeightMap[i]) ?? itemSize
        cellMetadataMap[i] = { offset, size }
        offset += size
      }

      if (isColumn) {
        this.lastColumnIndex = index
      } else {
        this.lastRowIndex = index
      }
    }

    return cellMetadataMap[index] || { offset: 0, size: 0 }
  }

  /** Exponential search followed by binary search — O(log n). */
  _findNearestIndexLinear(startIndex, offset, itemType) {
    const itemCount = itemType === ItemType.Column ? this.columnCount : this.rowCount
    if (itemCount === 0) return 0

    let index = startIndex
    let interval = 1

    while (index < itemCount && this._getCellMetaData(index, itemType).offset < offset) {
      index += interval
      interval *= 2
    }

    return this._findNearestIndexBinary(
      offset,
      Math.floor(index / 2),
      Math.min(index, itemCount - 1),
      itemType
    )
  }

  _findNearestIndexBinary(offset, low, high, itemType) {
    while (low <= high) {
      const mid = low + Math.floor((high - low) / 2)
      const midOffset = this._getCellMetaData(mid, itemType).offset
      if (midOffset === offset) {
        return mid
      } else if (midOffset < offset) {
        low = mid + 1
      } else {
        high = mid - 1
      }
    }
    return low > 0 ? low - 1 : 0
  }
}

export default CoordinateManager
