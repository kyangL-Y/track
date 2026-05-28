// cellRenderers.js - Ported from Teable base-renderer + cell renderers

// ── LRU cache (simple impl, no external dep) ─────────────────────────────────
class LRUCache {
  constructor(max = 1000) {
    this.max = max
    this.map = new Map()
  }
  get(k) {
    if (!this.map.has(k)) return undefined
    const v = this.map.get(k)
    this.map.delete(k)
    this.map.set(k, v)
    return v
  }
  set(k, v) {
    if (this.map.has(k)) this.map.delete(k)
    else if (this.map.size >= this.max) this.map.delete(this.map.keys().next().value)
    this.map.set(k, v)
  }
}

const singleLineCache = new LRUCache(1000)
const multiLineCache = new LRUCache(1000)

// ── Base primitives ───────────────────────────────────────────────────────────

export function drawRect(ctx, { x, y, width, height, radius = 0, fill, stroke, opacity }) {
  if (opacity != null) ctx.globalAlpha = opacity
  ctx.beginPath()
  if (radius) {
    ctx.moveTo(x + radius, y)
    ctx.lineTo(x + width - radius, y)
    ctx.quadraticCurveTo(x + width, y, x + width, y + radius)
    ctx.lineTo(x + width, y + height - radius)
    ctx.quadraticCurveTo(x + width, y + height, x + width - radius, y + height)
    ctx.lineTo(x + radius, y + height)
    ctx.quadraticCurveTo(x, y + height, x, y + height - radius)
    ctx.lineTo(x, y + radius)
    ctx.quadraticCurveTo(x, y, x + radius, y)
    ctx.closePath()
  } else {
    ctx.rect(x, y, width, height)
  }
  if (fill) {
    ctx.fillStyle = fill
    ctx.fill()
  }
  if (stroke) {
    ctx.strokeStyle = stroke
    ctx.stroke()
  }
  if (opacity != null) ctx.globalAlpha = 1
}

export function drawSingleLineText(
  ctx,
  {
    x = 0,
    y = 0,
    text,
    fill,
    fontSize = 13,
    textAlign = 'left',
    verticalAlign = 'middle',
    maxWidth = Infinity,
    needRender = true,
    isUnderline = false,
  }
) {
  const cacheKey = `${text}-${fontSize}-${maxWidth}`
  let info = singleLineCache.get(cacheKey)
  if (!info) {
    const ellipsis = '...'
    const ew = ctx.measureText(ellipsis).width
    let w = 0,
      dt = ''
    for (const ch of text) {
      const cw = ctx.measureText(ch).width
      if (w + cw > maxWidth) break
      dt += ch
      w += cw
    }
    if (dt.length < text.length) {
      while (w + ew > maxWidth && dt.length) {
        w -= ctx.measureText(dt[dt.length - 1]).width
        dt = dt.slice(0, -1)
      }
      dt += ellipsis
      w += ew
    }
    info = { text: dt, width: w }
    singleLineCache.set(cacheKey, info)
  }
  if (needRender) {
    if (fill) {
      ctx.fillStyle = fill
      ctx.strokeStyle = fill
    }
    ctx.textAlign = textAlign
    ctx.textBaseline = verticalAlign
    const offsetY = verticalAlign === 'middle' ? fontSize / 2 : 0
    ctx.fillText(info.text, x, y + offsetY)
    if (isUnderline) {
      const tw = ctx.measureText(info.text).width
      ctx.beginPath()
      ctx.moveTo(x, y + fontSize)
      ctx.lineTo(x + tw, y + fontSize)
      ctx.stroke()
    }
  }
  return info
}

export function drawMultiLineText(
  ctx,
  {
    x = 0,
    y = 0,
    text,
    maxWidth,
    maxLines = 1,
    lineHeight = 22,
    fill = 'black',
    fontSize = 13,
    textAlign = 'left',
    verticalAlign = 'middle',
    needRender = true,
    isUnderline = false,
  }
) {
  const fontKey = ctx.font || ''
  const cacheKey = `${fontKey}-${text}-${fontSize}-${maxWidth}-${maxLines}`
  let lines = multiLineCache.get(cacheKey)
  if (!lines) {
    lines = []
    const ellipsis = '...'
    const ew = ctx.measureText(ellipsis).width
    let cur = '',
      curW = 0
    for (let i = 0; i < text.length; i++) {
      const ch = text[i]
      if (ch === '\n') {
        if (lines.length + 1 === maxLines && i < text.length - 1) {
          lines.push({ text: cur + ellipsis, width: curW + ew })
          cur = ''
          curW = 0
          break
        }
        lines.push({ text: cur, width: curW })
        cur = ''
        curW = 0
        continue
      }
      const cw = ctx.measureText(ch).width
      if (curW + cw > maxWidth) {
        if (lines.length < maxLines - 1) {
          lines.push({ text: cur, width: curW })
          cur = ch
          curW = cw
        } else {
          if (curW + ew > maxWidth) {
            while (cur.length && curW + ew > maxWidth) {
              curW -= ctx.measureText(cur[cur.length - 1]).width
              cur = cur.slice(0, -1)
            }
          }
          lines.push({ text: cur + ellipsis, width: curW + ew })
          break
        }
      } else {
        cur += ch
        curW += cw
      }
    }
    if (lines.length < maxLines && cur) lines.push({ text: cur, width: curW })
    multiLineCache.set(cacheKey, lines)
  }
  const offsetY = verticalAlign === 'middle' ? fontSize / 2 : 0
  if (needRender) {
    if (fill) {
      ctx.fillStyle = fill
      ctx.strokeStyle = fill
    }
    ctx.textAlign = textAlign
    ctx.textBaseline = verticalAlign
    for (let j = 0; j < lines.length; j++) {
      ctx.fillText(lines[j].text, x, y + j * lineHeight + offsetY)
      if (isUnderline) {
        const tw = ctx.measureText(lines[j].text).width
        ctx.beginPath()
        ctx.moveTo(x, y + j * lineHeight + fontSize)
        ctx.lineTo(x + tw, y + j * lineHeight + fontSize)
        ctx.stroke()
      }
    }
  }
  return lines
}

export function drawCheckbox(ctx, { x, y, size, radius = 4, fill, stroke, isChecked = false }) {
  const s = isChecked ? size : size - 1
  drawRect(ctx, { x, y, width: s, height: s, radius, fill, stroke })
  if (stroke) ctx.strokeStyle = stroke
  if (isChecked) {
    ctx.save()
    ctx.beginPath()
    ctx.moveTo(x + size / 4.23, y + size / 1.97)
    ctx.lineTo(x + size / 2.42, y + size / 1.44)
    ctx.lineTo(x + size / 1.29, y + size / 3.25)
    ctx.lineJoin = 'round'
    ctx.lineCap = 'round'
    ctx.lineWidth = 1.5
    ctx.strokeStyle = stroke || '#fff'
    ctx.stroke()
    ctx.restore()
  }
}

export function drawRing(
  ctx,
  { x, y, radius, lineWidth, color, value, maxValue, startAngle = -Math.PI / 2 }
) {
  const angle = (value / maxValue) * 2 * Math.PI
  ctx.save()
  ctx.lineWidth = lineWidth
  ctx.lineCap = 'round'
  ctx.strokeStyle = color
  ctx.globalAlpha = 0.2
  ctx.beginPath()
  ctx.arc(x, y, radius, 0, 2 * Math.PI)
  ctx.stroke()
  ctx.strokeStyle = color
  ctx.globalAlpha = 1
  ctx.beginPath()
  ctx.arc(x, y, radius, startAngle, angle + startAngle)
  ctx.stroke()
  ctx.restore()
}

export function drawProcessBar(ctx, { x, y, width, height, radius = 4, value, maxValue, color }) {
  const pw = value > maxValue ? width : (value / maxValue) * width
  ctx.save()
  ctx.fillStyle = color
  ctx.globalAlpha = 0.2
  ctx.beginPath()
  drawRect(ctx, { x, y, width, height, radius })
  ctx.fill()
  ctx.save()
  ctx.beginPath()
  ctx.rect(x, y, pw, height)
  ctx.clip()
  ctx.fillStyle = color
  ctx.globalAlpha = 1
  drawRect(ctx, { x, y, width, height, radius })
  ctx.fill()
  ctx.restore()
  ctx.restore()
}

export function drawCommentCount(ctx, { x, y, count, theme }) {
  const { commentCountBg = '#fb923c', commentCountTextColor = '#ffffff' } = theme
  // Badge background (18x16 rounded rect)
  drawRect(ctx, {
    x,
    y,
    width: 18,
    height: 16,
    radius: 3,
    fill: commentCountBg,
    stroke: commentCountBg,
  })
  // Count text (centered)
  const text = count > 99 ? '99+' : String(count)
  ctx.font = '10px ' + (theme.fontFamily || 'sans-serif')
  ctx.fillStyle = commentCountTextColor
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(text, x + 9, y + 8)
}

// THEME
export const THEME = {
  // Font
  fontFamily: 'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
  fontSizeSM: 13,
  fontSizeXS: 12,
  fontSizeMD: 14,
  // Cell
  cellBg: '#ffffff',
  cellBgHovered: '#F7F7F7',
  cellBgSelected: '#F0F0F0',
  cellLineColor: '#d1d5db', // zinc-300 (更明显的边框)
  cellLineColorActived: '#000000',
  cellTextColor: '#18181b', // zinc-900
  cellHorizontalPadding: 8,
  cellVerticalPaddingMD: 10,
  cellVerticalPaddingXS: 3,
  cellTextLineHeight: 22,
  // Column header
  columnHeaderBg: '#fafafa', // zinc-50
  columnHeaderBgHovered: '#f4f4f5', // zinc-100
  columnHeaderNameColor: '#18181b',
  // Row header
  rowHeaderTextColor: '#71717a', // zinc-500
  rowHeaderBg: '#fafafa',
  // Icons
  staticWhite: '#ffffff',
  staticBlack: '#000000',
  iconSizeXS: 16,
  iconSizeSM: 20,
  iconFgCommon: '#6b7280',
  iconFgHighlight: '#facc15', // yellow-400
  iconBgSelected: '#000000',
  // Select options
  cellOptionBg: '#d4d4d8', // zinc-300
  cellOptionTextColor: '#000000',
  // Append row
  appendRowBg: '#fafafa',
  // Active/selection
  selectionBg: 'rgba(0,0,255,0.04)',
  activeOutline: '#000000',
  // Comment count badge
  commentCountBg: '#fb923c', // orange-400
  commentCountTextColor: '#ffffff',
}
export const CellType = {
  Text: 'text',
  Number: 'number',
  Boolean: 'boolean',
  Select: 'select',
  Rating: 'rating',
  Date: 'date',
}

export const textCellRenderer = {
  type: 'text',
  draw(cell, { ctx, rect, theme }) {
    const { displayData } = cell
    if (!displayData) return
    const { x, y, width, height } = rect
    const {
      cellTextColor,
      fontSizeSM,
      fontFamily,
      cellHorizontalPadding,
      cellVerticalPaddingMD,
      cellTextLineHeight,
    } = theme
    ctx.font = fontSizeSM + 'px ' + fontFamily
    const maxLines = height >= 64 ? 3 : height >= 44 ? 2 : 1
    drawMultiLineText(ctx, {
      x: x + cellHorizontalPadding,
      y: y + cellVerticalPaddingMD,
      text: String(displayData),
      maxLines,
      lineHeight: cellTextLineHeight,
      maxWidth: width - cellHorizontalPadding * 2,
      fill: cellTextColor,
      fontSize: fontSizeSM,
    })
  },
}

export const numberCellRenderer = {
  type: 'number',
  draw(cell, { ctx, rect, theme }) {
    const { displayData } = cell
    if (displayData == null || displayData === '') return
    const { x, y, width, height } = rect
    const { cellTextColor, fontSizeSM, fontFamily, cellHorizontalPadding } = theme
    ctx.font = fontSizeSM + 'px ' + fontFamily
    ctx.fillStyle = cellTextColor
    ctx.textBaseline = 'middle'
    ctx.textAlign = 'right'
    ctx.fillText(String(displayData), x + width - cellHorizontalPadding, y + height / 2)
  },
}

export const booleanCellRenderer = {
  type: 'boolean',
  draw(cell, { ctx, rect, theme }) {
    const { data } = cell
    const { x, y, width, height } = rect
    const { iconSizeSM } = theme
    const isChecked = !!data
    const size = Math.min(iconSizeSM, 18)
    const cx = x + width / 2 - size / 2,
      cy = y + height / 2 - size / 2
    drawCheckbox(ctx, {
      x: cx,
      y: cy,
      size,
      fill: isChecked ? 'rgba(59,130,246,0.16)' : '#ffffff',
      stroke: isChecked ? '#2563eb' : '#cbd5e1',
      isChecked,
    })
  },
}

export const selectCellRenderer = {
  type: 'select',
  draw(cell, { ctx, rect, theme }) {
    const { data, options = [] } = cell
    if (!data || (Array.isArray(data) && !data.length)) return
    const normalizedOptions = Array.isArray(options)
      ? options
      : Array.isArray(options?.options)
        ? options.options
        : []
    const values = Array.isArray(data) ? data : [data]
    const { x, y, width, height } = rect
    const { fontSizeSM, fontFamily, staticWhite, cellHorizontalPadding } = theme
    ctx.save()
    ctx.beginPath()
    ctx.rect(x, y, width, height)
    ctx.clip()
    ctx.font = fontSizeSM + 'px ' + fontFamily
    let curX = x + cellHorizontalPadding
    const tagY = y + (height - 20) / 2
    for (const val of values) {
      const opt = normalizedOptions.find(o => o.value === val || o.id === val || o.name === val)
      const label = opt ? opt.label || opt.name || String(val) : String(val)
      const color = opt && opt.color ? opt.color : '#6366f1'
      const textW = ctx.measureText(label).width
      const tagW = textW + 12
      if (curX + tagW > x + width - cellHorizontalPadding) break
      drawRect(ctx, { x: curX, y: tagY, width: tagW, height: 20, radius: 3, fill: color })
      ctx.fillStyle = staticWhite
      ctx.textBaseline = 'middle'
      ctx.textAlign = 'left'
      ctx.fillText(label, curX + 6, tagY + 10)
      curX += tagW + 4
    }
    ctx.restore()
  },
}

export const ratingCellRenderer = {
  type: 'rating',
  draw(cell, { ctx, rect, theme }) {
    const { data, max = 5, color } = cell
    if (data == null) return
    const { x, y, width, height } = rect
    const { iconSizeXS, iconFgHighlight, cellLineColor, cellHorizontalPadding } = theme
    const sz = iconSizeXS
    const sc = color || iconFgHighlight
    const vPad = (height - sz) / 2
    let curX = x + cellHorizontalPadding
    ctx.save()
    ctx.beginPath()
    ctx.rect(x, y, width, height)
    ctx.clip()
    for (let i = 0; i < max; i++) {
      const filled = i < data
      _drawStar(ctx, curX + sz / 2, y + vPad + sz / 2, sz / 2, filled ? sc : cellLineColor, filled)
      curX += sz + 3
    }
    ctx.restore()
  },
}

function _drawStar(ctx, cx, cy, r, color, filled) {
  ctx.beginPath()
  for (let i = 0; i < 10; i++) {
    const a = (i * Math.PI) / 5 - Math.PI / 2,
      rad = i % 2 === 0 ? r : r * 0.4
    const px = cx + Math.cos(a) * rad,
      py = cy + Math.sin(a) * rad
    i === 0 ? ctx.moveTo(px, py) : ctx.lineTo(px, py)
  }
  ctx.closePath()
  if (filled) {
    ctx.fillStyle = color
    ctx.fill()
  } else {
    ctx.strokeStyle = color
    ctx.lineWidth = 1
    ctx.stroke()
  }
}

export const dateCellRenderer = {
  type: 'date',
  draw(cell, { ctx, rect, theme }) {
    const { displayData } = cell
    if (!displayData) return
    const { x, y, width, height } = rect
    const { cellTextColor, fontSizeSM, fontFamily, cellHorizontalPadding } = theme
    ctx.font = fontSizeSM + 'px ' + fontFamily
    drawSingleLineText(ctx, {
      x: x + cellHorizontalPadding,
      y: y + height / 2 - fontSizeSM / 2,
      text: String(displayData),
      fill: cellTextColor,
      fontSize: fontSizeSM,
      maxWidth: width - cellHorizontalPadding * 2,
    })
  },
}

const _rmap = {}
;[
  textCellRenderer,
  numberCellRenderer,
  booleanCellRenderer,
  selectCellRenderer,
  ratingCellRenderer,
  dateCellRenderer,
].forEach(r => {
  _rmap[r.type] = r
})
export function getCellRenderer(t) {
  return _rmap[t] || textCellRenderer
}

export function fieldTypeToCellType(ft) {
  switch (String(ft).toLowerCase()) {
    case 'number':
    case 'currency':
    case 'percent':
    case 'formula':
      return 'number'
    case 'boolean':
    case 'checkbox':
      return 'boolean'
    case 'select':
    case 'singleselect':
    case 'single_select':
    case 'multiselect':
    case 'multi_select':
    case 'tags':
      return 'select'
    case 'rating':
      return 'rating'
    case 'date':
    case 'datetime':
      return 'date'
    default:
      return 'text'
  }
}

export function buildCellFromRecord(record, field, fieldIndex) {
  // Try multiple key formats: id, key, fieldKey, or index
  const key = field.id || field.key || field.fieldKey || fieldIndex

  // Try to get value from multiple possible locations
  let raw = null
  if (record.data && record.data[key] != null) {
    raw = record.data[key]
  } else if (record[key] != null) {
    raw = record[key]
  } else if (record.values && record.values[key] != null) {
    raw = record.values[key]
  } else if (field.fieldKey && record[field.fieldKey] != null) {
    raw = record[field.fieldKey]
  }

  const normalizedOptions = Array.isArray(field.options)
    ? field.options
    : Array.isArray(field.options?.options)
      ? field.options.options
      : Array.isArray(field.choices)
        ? field.choices
        : []

  return {
    type: fieldTypeToCellType(field.type || field.fieldType),
    data: raw,
    displayData: raw != null ? String(raw) : '',
    options: normalizedOptions,
    max: field.max || 5,
    color: field.color || null,
    readonly: field.readonly || false,
  }
}
