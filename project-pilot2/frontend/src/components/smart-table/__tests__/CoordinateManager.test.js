import { describe, expect, it } from 'vitest'
import { CoordinateManager } from '../CoordinateManager.js'

describe('CoordinateManager', () => {
  it('defaults freeze columns to 0 when not provided', () => {
    const manager = new CoordinateManager({
      columnCount: 3,
      columnWidth: 120,
      columnInitSize: 70,
    })

    expect(manager.freezeColumnCount).toBe(0)
    expect(manager.freezeRegionWidth).toBe(70)
  })

  it('maps column offsets relative to the data area instead of double-counting the row header', () => {
    const manager = new CoordinateManager({
      columnCount: 3,
      columnWidth: 120,
      columnInitSize: 70,
      freezeColumnCount: 1,
    })

    expect(manager.getColumnIndexAtOffset(0)).toBe(0)
    expect(manager.getColumnIndexAtOffset(119)).toBe(0)
    expect(manager.getColumnIndexAtOffset(120)).toBe(1)
    expect(manager.getColumnIndexAtOffset(239)).toBe(1)
    expect(manager.getColumnIndexAtOffset(240)).toBe(2)
  })

  it('maps row offsets relative to the data area instead of double-counting the header row', () => {
    const manager = new CoordinateManager({
      rowCount: 3,
      rowHeight: 36,
      rowInitSize: 32,
    })

    expect(manager.getRowIndexAtOffset(0)).toBe(0)
    expect(manager.getRowIndexAtOffset(35)).toBe(0)
    expect(manager.getRowIndexAtOffset(36)).toBe(1)
    expect(manager.getRowIndexAtOffset(71)).toBe(1)
    expect(manager.getRowIndexAtOffset(72)).toBe(2)
  })

  it('keeps hit testing aligned for frozen and scrollable columns after horizontal scroll', () => {
    const manager = new CoordinateManager({
      rowCount: 4,
      columnCount: 4,
      rowHeight: 40,
      columnWidth: 120,
      rowInitSize: 32,
      columnInitSize: 70,
      freezeColumnCount: 1,
    })

    expect(manager.getCellFromPixel(80, 42, 0, 0)).toEqual({
      rowIndex: 0,
      columnIndex: 0,
    })

    expect(manager.getCellFromPixel(205, 42, 0, 0)).toEqual({
      rowIndex: 0,
      columnIndex: 1,
    })

    expect(manager.getCellFromPixel(205, 42, 120, 0)).toEqual({
      rowIndex: 0,
      columnIndex: 2,
    })
  })
})
