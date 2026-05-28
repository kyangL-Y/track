<template>
  <div
    ref="containerRef"
    class="grid-canvas-wrap"
    @wheel.prevent="onWheel"
    @mousemove="onMouseMove"
    @mouseleave="onMouseLeave"
    @mousedown="onMouseDown"
    @click="onClick"
    @dblclick="onDblClick"
  >
    <canvas ref="canvasRef" class="grid-canvas" />
    <!-- inline cell editor -->
    <textarea
      v-if="editingCell"
      ref="editorRef"
      v-model="editingValue"
      class="cell-editor"
      :style="editorStyle"
      @keydown.enter.exact.prevent="commitEdit"
      @keydown.tab.prevent="commitEdit"
      @keydown.esc="cancelEdit"
      @blur="commitEdit"
    />
    <div class="scrollbar-x-wrap">
      <div class="scrollbar-x-thumb" :style="scrollThumbXStyle" @mousedown.prevent="onThumbXDown" />
    </div>
    <div class="scrollbar-y-wrap">
      <div class="scrollbar-y-thumb" :style="scrollThumbYStyle" @mousedown.prevent="onThumbYDown" />
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch, onMounted, onBeforeUnmount, shallowRef, nextTick } from 'vue'
  import { CoordinateManager } from './CoordinateManager.js'
  import {
    getCellRenderer,
    buildCellFromRecord,
    fieldTypeToCellType,
    THEME,
    drawCheckbox,
    drawSingleLineText,
    drawMultiLineText,
    drawCommentCount,
  } from './cellRenderers.js'

  const DEFAULT_ROW_HEAD_WIDTH = 70
  const COL_HEAD_HEIGHT = 44
  const DEFAULT_ROW_H = 42
  const DEFAULT_COL_W = 150
  const CELL_PAD = 8

  const CLR = {
    headerBg: '#f8f9fa',
    headerText: '#374151',
    headerBorder: '#d1d5db',
    cellBg: '#ffffff',
    cellBgAlt: '#ffffff',
    cellBorder: '#dde3ea',
    cellText: '#111827',
    frozenShad: 'rgba(0,0,0,0.06)',
    activeOutline: '#2563eb',
    selRowBg: '#eff6ff',
    hoverBg: '#f3f4f6',
    rowHeadBg: '#f8f9fa',
    rowHeadText: '#6b7280',
  }

  const props = defineProps({
    fields: { type: Array, default: () => [] },
    records: { type: Array, default: () => [] },
    activeCell: { type: Object, default: null },
    selectedRecords: { type: Set, default: () => new Set() },
    frozenCols: { type: Set, default: () => new Set() },
    columnWidthMap: { type: Object, default: () => ({}) },
    commentCountMap: { type: Object, default: () => ({}) }, // { rowIndex: count }
    rowControls: {
      type: Array,
      default: () => [{ type: 'checkbox' }, { type: 'drag' }, { type: 'expand' }],
    },
    rowIndexVisible: { type: Boolean, default: true },
    rowHeight: { type: String, default: 'standard' },
  })

  const rowHeadWidth = computed(() => {
    const controlCount = Math.max(
      1,
      Array.isArray(props.rowControls) ? props.rowControls.length : 0
    )
    let width = DEFAULT_ROW_HEAD_WIDTH
    if (controlCount === 1) width = 38
    else if (controlCount === 2) width = 54
    if (props.rowIndexVisible) width = Math.max(width, 46)
    return width
  })

  const emit = defineEmits([
    'cell-click',
    'cell-dbl-click',
    'header-click',
    'header-dbl-click',
    'row-select',
    'scroll-change',
    'column-resize',
    'cell-edit',
  ])

  const containerRef = ref(null)
  const canvasRef = ref(null)
  const scrollLeft = ref(0)
  const scrollTop = ref(0)
  const hoverCell = ref(null)
  const containerW = ref(800)
  const containerH = ref(600)
  const coord = shallowRef(null)
  const rowHeightPx = computed(() => {
    if (props.rowHeight === 'compact') return 34
    if (props.rowHeight === 'comfortable') return 52
    return DEFAULT_ROW_H
  })

  function countFrozen() {
    if (!props.frozenCols?.size) return 0
    let n = 0
    for (let i = 0; i < props.fields.length; i++) {
      const field = props.fields[i]
      const fieldKey = field?.fieldKey ?? field?.id ?? i
      if (props.frozenCols.has(fieldKey)) n++
      else break
    }
    return n
  }

  function getRecordId(record, rowIndex) {
    return record?._id ?? record?.id ?? rowIndex
  }

  function isSequenceField(field) {
    const fieldType = String(field?.fieldType || field?.type || '').toLowerCase()
    const fieldName = String(field?.name || field?.label || '').trim()
    return Boolean(
      field?.isSequence ||
      field?.fieldKey === '__sequence__' ||
      fieldType === 'auto_number' ||
      fieldName === '序号' ||
      fieldName === '编号'
    )
  }

  function isCheckboxLikeField(field) {
    const fieldType = String(field?.fieldType || field?.type || '')
      .trim()
      .toLowerCase()
      .replace(/[\s-]+/g, '_')
    return ['checkbox', 'boolean', 'switch', 'toggle', 'check', 'check_box', 'bool'].includes(
      fieldType
    )
  }

  function isGroupHeaderRecord(record) {
    return Boolean(record?.__groupHeader)
  }

  function drawGroupHeaderRow(ctx, rowY, rowH, rowRecord) {
    const title = String(rowRecord?.__groupLabel ?? '未分组')
    const count = Number(rowRecord?.__groupCount || 0)
    const collapsed = Boolean(rowRecord?.__groupCollapsed)
    const prefix = collapsed ? '▸' : '▾'

    ctx.fillStyle = '#f8fafc'
    ctx.fillRect(0, rowY, containerW.value, rowH)

    ctx.strokeStyle = '#d8dee7'
    ctx.lineWidth = 0.5
    ctx.beginPath()
    ctx.moveTo(rowHeadWidth.value, rowY + 0.5)
    ctx.lineTo(containerW.value, rowY + 0.5)
    ctx.moveTo(rowHeadWidth.value, rowY + rowH - 0.5)
    ctx.lineTo(containerW.value, rowY + rowH - 0.5)
    ctx.stroke()

    ctx.font = `600 ${THEME.fontSizeSM}px ${THEME.fontFamily}`
    drawSingleLineText(ctx, {
      x: rowHeadWidth.value + 10,
      y: Math.floor(rowY + rowH / 2),
      text: `${prefix} ${title}`,
      fill: '#334155',
      fontSize: THEME.fontSizeSM,
      maxWidth: Math.max(80, containerW.value - rowHeadWidth.value - 110),
      verticalAlign: 'middle',
    })

    ctx.font = `500 ${THEME.fontSizeXS}px ${THEME.fontFamily}`
    drawSingleLineText(ctx, {
      x: containerW.value - 12,
      y: Math.floor(rowY + rowH / 2),
      text: `记录数 ${count}`,
      textAlign: 'right',
      fill: '#64748b',
      fontSize: THEME.fontSizeXS,
      maxWidth: 96,
      verticalAlign: 'middle',
    })
  }

  function buildCoord() {
    coord.value = new CoordinateManager({
      rowHeight: rowHeightPx.value,
      columnWidth: DEFAULT_COL_W,
      rowCount: props.records.length,
      columnCount: props.fields.length,
      containerWidth: containerW.value,
      containerHeight: containerH.value,
      rowInitSize: COL_HEAD_HEIGHT,
      columnInitSize: rowHeadWidth.value,
      columnWidthMap: props.columnWidthMap,
      freezeColumnCount: countFrozen(),
    })
  }

  const visibleRegion = computed(() => {
    const c = coord.value
    if (!c) return { rowStart: 0, rowStop: 0, colStart: 0, colStop: 0 }
    const rowStart = c.getRowStartIndex(scrollTop.value)
    const rowStop = c.getRowStopIndex(rowStart, scrollTop.value, containerH.value)
    const colStart = c.getColumnStartIndex(scrollLeft.value)
    const colStop = c.getColumnStopIndex(colStart, scrollLeft.value, containerW.value)
    return { rowStart, rowStop, colStart, colStop }
  })

  const scrollThumbXStyle = computed(() => {
    const c = coord.value
    if (!c || c.totalWidth <= containerW.value) return { display: 'none' }
    const trackW = containerW.value - rowHeadWidth.value
    const thumbW = Math.max(40, (trackW * containerW.value) / c.totalWidth)
    const maxScroll = c.totalWidth - containerW.value
    const left = rowHeadWidth.value + (scrollLeft.value / maxScroll) * (trackW - thumbW)
    return { width: thumbW + 'px', transform: `translateX(${left}px)` }
  })

  const scrollThumbYStyle = computed(() => {
    const c = coord.value
    if (!c || c.totalHeight <= containerH.value) return { display: 'none' }
    const trackH = containerH.value - COL_HEAD_HEIGHT
    const thumbH = Math.max(40, (trackH * containerH.value) / c.totalHeight)
    const maxScroll = c.totalHeight - containerH.value
    const top = COL_HEAD_HEIGHT + (scrollTop.value / maxScroll) * (trackH - thumbH)
    return { height: thumbH + 'px', transform: `translateY(${top}px)` }
  })

  // ── Canvas draw ──────────────────────────────────────────────────────────────

  function getCtx() {
    const canvas = canvasRef.value
    if (!canvas) return null
    const dpr = window.devicePixelRatio || 1
    const w = containerW.value
    const h = containerH.value

    if (canvas.width !== w * dpr || canvas.height !== h * dpr) {
      canvas.width = w * dpr
      canvas.height = h * dpr
      canvas.style.width = w + 'px'
      canvas.style.height = h + 'px'
    }
    const ctx = canvas.getContext('2d')
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    return ctx
  }

  function drawAll() {
    const ctx = getCtx()
    if (!ctx || !coord.value) return
    ctx.clearRect(0, 0, containerW.value, containerH.value)
    drawCells(ctx)
    drawRowHead(ctx)
    drawColHead(ctx)
    drawFreezeShade(ctx)
    drawActiveCell(ctx)
  }

  function renderCell(ctx, ri, ci, colX, rowY, colW, rowH, isFrozen) {
    const field = props.fields[ci]
    if (!field) return
    if (isSequenceField(field)) {
      drawSingleLineText(ctx, {
        x: colX + Math.floor(colW / 2),
        y: rowY + 9,
        text: String(ri + 1),
        textAlign: 'center',
        fill: THEME.cellTextColor || CLR.cellText,
        fontSize: THEME.fontSizeXS || 12,
        maxWidth: colW - CELL_PAD * 2,
      })
      return
    }
    const rec = props.records[ri]
    if (!rec) return
    const cell = buildCellFromRecord(rec, field, ci)
    const renderer = getCellRenderer(cell.type)
    if (!renderer) return
    ctx.save()
    ctx.beginPath()
    ctx.rect(colX, rowY, colW, rowH)
    ctx.clip()
    renderer.draw(cell, {
      ctx,
      rect: { x: colX, y: rowY, width: colW, height: rowH },
      theme: THEME,
      isActive: props.activeCell?.colIndex === ci && props.activeCell?.rowIndex === ri,
    })
    ctx.restore()
  }

  function drawCells(ctx) {
    const c = coord.value
    const { rowStart, rowStop, colStart, colStop } = visibleRegion.value
    const drawCellDivider = (colX, rowY, colW, rowH) => {
      const lineY = rowY + rowH - 0.5
      const lineX = colX + colW - 0.5
      ctx.strokeStyle = CLR.cellBorder
      ctx.lineWidth = 0.5
      ctx.beginPath()
      ctx.moveTo(colX, lineY)
      ctx.lineTo(colX + colW, lineY)
      ctx.moveTo(lineX, rowY)
      ctx.lineTo(lineX, rowY + rowH)
      ctx.stroke()
    }

    // scrollable columns
    for (let ri = rowStart; ri <= rowStop; ri++) {
      const rowRecord = props.records[ri]
      const rowY = c.getRowOffset(ri) - scrollTop.value
      const rowH = c.getRowHeight(ri)
      if (isGroupHeaderRecord(rowRecord)) {
        drawGroupHeaderRow(ctx, rowY, rowH, rowRecord)
        continue
      }
      const isAlt = ri % 2 === 1
      const isSel = props.selectedRecords.has(getRecordId(props.records[ri], ri))
      for (let ci = colStart; ci <= colStop; ci++) {
        const colX = c.getColumnOffset(ci) - scrollLeft.value
        const colW = c.getColumnWidth(ci)
        ctx.fillStyle = isSel ? CLR.selRowBg : isAlt ? CLR.cellBgAlt : CLR.cellBg
        if (hoverCell.value?.rowIndex === ri && hoverCell.value?.colIndex === ci)
          ctx.fillStyle = CLR.hoverBg
        ctx.fillRect(colX, rowY, colW, rowH)
        drawCellDivider(colX, rowY, colW, rowH)
        renderCell(ctx, ri, ci, colX, rowY, colW, rowH, false)
      }
    }
    // frozen columns
    const fc = c.freezeColumnCount
    for (let ri = rowStart; ri <= rowStop; ri++) {
      const rowRecord = props.records[ri]
      if (isGroupHeaderRecord(rowRecord)) continue
      const rowY = c.getRowOffset(ri) - scrollTop.value
      const rowH = c.getRowHeight(ri)
      const isSel = props.selectedRecords.has(getRecordId(props.records[ri], ri))
      for (let ci = 0; ci < fc; ci++) {
        const colX = c.getColumnOffset(ci)
        const colW = c.getColumnWidth(ci)
        ctx.fillStyle = isSel ? CLR.selRowBg : ri % 2 ? CLR.cellBgAlt : CLR.cellBg
        ctx.fillRect(colX, rowY, colW, rowH)
        drawCellDivider(colX, rowY, colW, rowH)
        renderCell(ctx, ri, ci, colX, rowY, colW, rowH, true)
      }
    }
  }

  // Row control icons (Unicode as fallback for sprites)
  const ROW_CONTROL_ICONS = {
    drag: '⋮⋮', // vertical dots
    expand: '▸', // right triangle
    checkbox: null, // handled by drawCheckbox
  }

  function drawRowHead(ctx) {
    const c = coord.value
    const { rowStart, rowStop } = visibleRegion.value
    const hc = hoverCell.value
    const iconSize = THEME.iconSizeXS
    const halfSize = iconSize / 2
    const iconPaddingTop = 8
    const controlCount = Math.max(1, props.rowControls.length)

    for (let ri = rowStart; ri <= rowStop; ri++) {
      const rowRecord = props.records[ri]
      const rowY = c.getRowOffset(ri) - scrollTop.value
      const rowH = c.getRowHeight(ri)
      const isChecked = props.selectedRecords.has(getRecordId(props.records[ri], ri))
      const isHover = hc && hc.rowIndex === ri && hc.colIndex === -1
      const commentCount = props.commentCountMap[ri] || 0

      if (isGroupHeaderRecord(rowRecord)) {
        ctx.fillStyle = '#f8fafc'
        ctx.fillRect(0, rowY, rowHeadWidth.value, rowH)
        ctx.strokeStyle = '#d8dee7'
        ctx.lineWidth = 0.5
        ctx.beginPath()
        ctx.moveTo(0, rowY + 0.5)
        ctx.lineTo(rowHeadWidth.value, rowY + 0.5)
        ctx.moveTo(0, rowY + rowH - 0.5)
        ctx.lineTo(rowHeadWidth.value, rowY + rowH - 0.5)
        ctx.moveTo(rowHeadWidth.value, rowY)
        ctx.lineTo(rowHeadWidth.value, rowY + rowH)
        ctx.stroke()
        ctx.font = `${THEME.fontSizeSM}px ${THEME.fontFamily}`
        ctx.fillStyle = '#64748b'
        ctx.textAlign = 'center'
        ctx.textBaseline = 'middle'
        ctx.fillText(
          rowRecord.__groupCollapsed ? '▸' : '▾',
          rowHeadWidth.value / 2,
          rowY + rowH / 2
        )
        continue
      }

      // Background
      ctx.fillStyle = THEME.rowHeaderBg || CLR.rowHeadBg
      ctx.fillRect(0, rowY, rowHeadWidth.value, rowH)

      // Border (top + bottom + right)
      ctx.strokeStyle = THEME.cellLineColor
      ctx.lineWidth = 0.5
      ctx.beginPath()
      ctx.moveTo(0, rowY)
      ctx.lineTo(rowHeadWidth.value, rowY)
      ctx.moveTo(0, rowY + rowH)
      ctx.lineTo(rowHeadWidth.value, rowY + rowH)
      // Right border
      ctx.moveTo(rowHeadWidth.value, rowY)
      ctx.lineTo(rowHeadWidth.value, rowY + rowH)
      ctx.stroke()

      // Comment count badge (always show if exists, positioned at control slot 2)
      if (commentCount > 0) {
        const controlSize = rowHeadWidth.value / controlCount
        const badgeSlot = Math.min(2, controlCount - 1)
        const offsetX = controlSize * (badgeSlot + 0.5)
        drawCommentCount(ctx, {
          x: offsetX - 9,
          y: rowY + iconPaddingTop,
          count: commentCount,
          theme: THEME,
        })
      }

      // Show controls on hover or when selected
      if (isChecked || isHover) {
        const controlSize = rowHeadWidth.value / controlCount
        for (let i = 0; i < props.rowControls.length; i++) {
          const control = props.rowControls[i]
          const offsetX = controlSize * (i + 0.5)

          if (control.type === 'checkbox') {
            drawCheckbox(ctx, {
              x: offsetX - halfSize,
              y: rowY + iconPaddingTop,
              size: iconSize,
              stroke: isChecked ? THEME.staticWhite : THEME.rowHeaderTextColor,
              fill: isChecked ? THEME.iconBgSelected : undefined,
              isChecked,
            })
          } else {
            // Skip expand icon if checked and not hovering and rowIndexVisible and has comment
            if (
              isChecked &&
              !isHover &&
              props.rowIndexVisible &&
              control.type === 'expand' &&
              commentCount > 0
            ) {
              continue
            }
            // Skip if comment count occupies this slot
            if (commentCount > 0 && control.type === 'expand') {
              continue
            }
            // Draw icon (emoji fallback)
            const icon = ROW_CONTROL_ICONS[control.type] || control.icon || '•'
            ctx.font = `${iconSize}px system-ui, sans-serif`
            ctx.fillStyle = THEME.iconFgCommon
            ctx.textAlign = 'center'
            ctx.textBaseline = 'middle'
            ctx.fillText(icon, offsetX, rowY + iconPaddingTop + halfSize)
          }
        }
      } else if (props.rowIndexVisible) {
        // Show row number (default state)
        ctx.font = `${THEME.fontSizeXS}px ${THEME.fontFamily}`
        drawSingleLineText(ctx, {
          x: rowHeadWidth.value / 2,
          y: rowY + 10,
          text: String(ri + 1),
          textAlign: 'center',
          fill: THEME.rowHeaderTextColor,
          fontSize: THEME.fontSizeXS,
        })
      }
    }
  }

  function drawColHead(ctx) {
    const c = coord.value
    const { colStart, colStop } = visibleRegion.value
    const headPad = 8

    // Corner
    ctx.fillStyle = THEME.columnHeaderBg
    ctx.fillRect(0, 0, rowHeadWidth.value, COL_HEAD_HEIGHT)
    ctx.strokeStyle = THEME.cellLineColor
    ctx.lineWidth = 0.5
    ctx.beginPath()
    ctx.moveTo(0, COL_HEAD_HEIGHT)
    ctx.lineTo(rowHeadWidth.value, COL_HEAD_HEIGHT)
    ctx.moveTo(rowHeadWidth.value, 0)
    ctx.lineTo(rowHeadWidth.value, COL_HEAD_HEIGHT)
    ctx.stroke()

    // Helper function to draw a single column header
    const drawSingleColHead = (ci, colX, colW) => {
      const field = props.fields[ci]
      if (!field) return

      // Background
      ctx.fillStyle = THEME.columnHeaderBg
      ctx.fillRect(colX, 0, colW, COL_HEAD_HEIGHT)

      // Border (bottom + right)
      ctx.strokeStyle = THEME.cellLineColor
      ctx.lineWidth = 0.5
      ctx.beginPath()
      ctx.moveTo(colX, COL_HEAD_HEIGHT)
      ctx.lineTo(colX + colW, COL_HEAD_HEIGHT)
      ctx.moveTo(colX + colW, 0)
      ctx.lineTo(colX + colW, COL_HEAD_HEIGHT)
      ctx.stroke()

      // Field name (enterprise style: no header icon)
      const textX = colX + headPad
      const maxTextWidth = colW - headPad * 2
      ctx.font = `${THEME.fontSizeSM}px ${THEME.fontFamily}`
      ctx.save()
      ctx.beginPath()
      ctx.rect(textX, 0, maxTextWidth, COL_HEAD_HEIGHT)
      ctx.clip()
      drawSingleLineText(ctx, {
        x: textX,
        y: Math.floor(COL_HEAD_HEIGHT / 2),
        text: field.name || '',
        fontSize: THEME.fontSizeSM,
        maxWidth: maxTextWidth,
        fill: THEME.columnHeaderNameColor,
        verticalAlign: 'middle',
      })
      ctx.restore()
    }

    // Scrolled columns
    for (let ci = colStart; ci <= colStop; ci++) {
      const colX = c.getColumnOffset(ci) - scrollLeft.value
      const colW = c.getColumnWidth(ci)
      drawSingleColHead(ci, colX, colW)
    }

    // Frozen column headers (unscrolled)
    for (let ci = 0; ci < c.freezeColumnCount; ci++) {
      const colX = c.getColumnOffset(ci)
      const colW = c.getColumnWidth(ci)
      drawSingleColHead(ci, colX, colW)
    }
  }

  function drawFreezeShade(ctx) {
    const c = coord.value
    if (!c || c.freezeColumnCount <= 0) return
    const x = c.freezeRegionWidth
    ctx.strokeStyle = 'rgba(203, 213, 225, 0.8)'
    ctx.lineWidth = 1
    ctx.beginPath()
    ctx.moveTo(x + 0.5, COL_HEAD_HEIGHT)
    ctx.lineTo(x + 0.5, containerH.value)
    ctx.stroke()
  }

  function drawActiveCell(ctx) {
    const a = props.activeCell
    if (!a) return
    const c = coord.value
    const { rowIndex: ri, colIndex: ci } = a
    if (isGroupHeaderRecord(props.records[ri])) return
    const isFrozen = ci < c.freezeColumnCount
    const colX = c.getColumnOffset(ci) - (isFrozen ? 0 : scrollLeft.value)
    const colW = c.getColumnWidth(ci)
    const rowY = c.getRowOffset(ri) - scrollTop.value
    const rowH = c.getRowHeight(ri)
    ctx.strokeStyle = CLR.activeOutline
    ctx.lineWidth = 2
    ctx.strokeRect(colX + 1, rowY + 1, colW - 2, rowH - 2)
  }

  // ── Scroll ────────────────────────────────────────────────────────────────────

  function clampScroll() {
    const c = coord.value
    if (!c) return
    const maxX = Math.max(0, c.totalWidth - containerW.value)
    const maxY = Math.max(0, c.totalHeight - containerH.value)
    scrollLeft.value = Math.min(Math.max(0, scrollLeft.value), maxX)
    scrollTop.value = Math.min(Math.max(0, scrollTop.value), maxY)
  }

  function onWheel(e) {
    scrollLeft.value += e.deltaX
    scrollTop.value += e.deltaY
    clampScroll()
    drawAll()
    emit('scroll-change', { scrollLeft: scrollLeft.value, scrollTop: scrollTop.value })
  }

  // ── Mouse ─────────────────────────────────────────────────────────────────────

  function hitTest(e) {
    const c = coord.value
    if (!c) return null
    const rect = canvasRef.value.getBoundingClientRect()
    const x = e.clientX - rect.left
    const y = e.clientY - rect.top

    if (y < COL_HEAD_HEIGHT) {
      // header row
      if (x < rowHeadWidth.value) return { area: 'corner' }
      const offsetX = x - rowHeadWidth.value + scrollLeft.value
      const ci = c.getColumnIndexAtOffset(offsetX)
      if (ci < 0 || ci >= props.fields.length) return null
      return { area: 'header', colIndex: ci }
    }
    if (x < rowHeadWidth.value) {
      const offsetY = y - COL_HEAD_HEIGHT + scrollTop.value
      const ri = c.getRowIndexAtOffset(offsetY)
      if (ri < 0 || ri >= props.records.length) return null
      return { area: 'rowhead', rowIndex: ri }
    }
    const offsetX = x - rowHeadWidth.value + scrollLeft.value
    const offsetY = y - COL_HEAD_HEIGHT + scrollTop.value
    const ci = c.getColumnIndexAtOffset(offsetX)
    const ri = c.getRowIndexAtOffset(offsetY)
    if (ci < 0 || ri < 0 || ci >= props.fields.length || ri >= props.records.length) return null
    return { area: 'cell', rowIndex: ri, colIndex: ci }
  }

  function onMouseMove(e) {
    if (resizeColIndex.value !== null) return // handled by window listener
    const rect = canvasRef.value.getBoundingClientRect()
    const x = e.clientX - rect.left
    const y = e.clientY - rect.top
    const rci = getResizeColAt(x, y)
    if (rci >= 0) {
      canvasRef.value.style.cursor = 'col-resize'
      hoverCell.value = null
      return
    }
    canvasRef.value.style.cursor = ''
    const hit = hitTest(e)
    const prev = hoverCell.value
    if (hit?.area === 'cell') {
      if (prev?.rowIndex !== hit.rowIndex || prev?.colIndex !== hit.colIndex) {
        hoverCell.value = { rowIndex: hit.rowIndex, colIndex: hit.colIndex }
        drawAll()
      }
    } else if (hit?.area === 'rowhead') {
      // Row header hover: set colIndex = -1 to indicate row header
      if (prev?.rowIndex !== hit.rowIndex || prev?.colIndex !== -1) {
        hoverCell.value = { rowIndex: hit.rowIndex, colIndex: -1 }
        drawAll()
      }
    } else if (prev) {
      hoverCell.value = null
      drawAll()
    }
  }

  function onMouseLeave() {
    if (hoverCell.value) {
      hoverCell.value = null
      drawAll()
    }
    if (resizeColIndex.value !== null) return
    canvasRef.value && (canvasRef.value.style.cursor = '')
  }

  // ── Column resize drag ────────────────────────────────────────────────────────

  const resizeColIndex = ref(null) // col index being resized
  const RESIZE_HIT_PX = 6 // px from col right edge to trigger resize cursor

  function getResizeColAt(x, y) {
    // Only active in header row
    if (y > COL_HEAD_HEIGHT) return -1
    const c = coord.value
    if (!c) return -1
    // check frozen cols first
    let screenX = rowHeadWidth.value
    for (let i = 0; i < c.freezeColumnCount; i++) {
      const w = c.getColumnWidth(i)
      const edge = screenX + w
      if (Math.abs(x - edge) <= RESIZE_HIT_PX) return i
      screenX = edge
      if (screenX > x + RESIZE_HIT_PX) return -1
    }
    // scrollable cols
    const { colStart, colStop } = visibleRegion.value
    for (let i = colStart; i <= colStop; i++) {
      const edge = c.getColumnOffset(i) - scrollLeft.value + c.getColumnWidth(i)
      if (Math.abs(x - edge) <= RESIZE_HIT_PX) return i
    }
    return -1
  }

  function onColResizeMouseDown(e, colIndex, startX) {
    const c = coord.value
    const startW = c.getColumnWidth(colIndex)
    resizeColIndex.value = colIndex
    const move = ev => {
      const diff = ev.clientX - startX
      const newW = Math.max(40, startW + diff)
      c.columnWidthMap[colIndex] = newW
      c._invalidateColumnCache?.()
      clampScroll()
      drawAll()
    }
    const up = ev => {
      window.removeEventListener('mousemove', move)
      window.removeEventListener('mouseup', up)
      const newW = c.getColumnWidth(colIndex)
      resizeColIndex.value = null
      canvasRef.value.style.cursor = ''
      emit('column-resize', { colIndex, width: newW, field: props.fields[colIndex] })
    }
    window.addEventListener('mousemove', move)
    window.addEventListener('mouseup', up)
  }

  function onClick(e) {
    const hit = hitTest(e)
    if (!hit) return
    if (hit.area === 'cell') emit('cell-click', { rowIndex: hit.rowIndex, colIndex: hit.colIndex })
    if (hit.area === 'header') emit('header-click', { colIndex: hit.colIndex })
    if (hit.area === 'rowhead') emit('row-select', { rowIndex: hit.rowIndex })
  }

  function onMouseDown(e) {
    const rect = canvasRef.value.getBoundingClientRect()
    const x = e.clientX - rect.left
    const y = e.clientY - rect.top
    const rci = getResizeColAt(x, y)
    if (rci >= 0) {
      e.preventDefault()
      onColResizeMouseDown(e, rci, e.clientX)
    }
  }

  function onDblClick(e) {
    const hit = hitTest(e)
    if (hit?.area === 'cell') {
      const rowRecord = props.records[hit.rowIndex]
      if (isGroupHeaderRecord(rowRecord)) return
      emit('cell-dbl-click', { rowIndex: hit.rowIndex, colIndex: hit.colIndex })
      openEditor(hit.rowIndex, hit.colIndex)
      return
    }
    if (hit?.area === 'header') {
      emit('header-dbl-click', { colIndex: hit.colIndex })
    }
  }

  // ── Inline cell editor ────────────────────────────────────────────────────────

  const editorRef = ref(null)
  const editingCell = ref(null) // { rowIndex, colIndex }
  const editingValue = ref('')

  const editorStyle = computed(() => {
    const cell = editingCell.value
    const c = coord.value
    if (!cell || !c) return {}
    const { rowIndex, colIndex } = cell
    const isFrozen = colIndex < c.freezeColumnCount
    const x = c.getColumnOffset(colIndex) - (isFrozen ? 0 : scrollLeft.value)
    const y = c.getRowOffset(rowIndex) - scrollTop.value
    const w = c.getColumnWidth(colIndex)
    const h = c.getRowHeight(rowIndex)
    return {
      left: x + 'px',
      top: y + 'px',
      width: w + 'px',
      minHeight: h + 'px',
    }
  })

  function openEditor(rowIndex, colIndex) {
    const record = props.records[rowIndex]
    const field = props.fields[colIndex]
    if (!record || !field) return
    if (isGroupHeaderRecord(record)) return
    if (isSequenceField(field) || isCheckboxLikeField(field)) return
    const fieldKey = field.fieldKey ?? field.id ?? field.key ?? colIndex
    editingCell.value = { rowIndex, colIndex }
    editingValue.value = record?.data?.[fieldKey] ?? record?.[fieldKey] ?? ''
    nextTick(() => {
      editorRef.value?.focus()
      editorRef.value?.select()
    })
  }

  function commitEdit() {
    if (!editingCell.value) return
    const { rowIndex, colIndex } = editingCell.value
    const field = props.fields[colIndex]
    emit('cell-edit', {
      rowIndex,
      colIndex,
      field,
      record: props.records[rowIndex],
      value: editingValue.value,
    })
    editingCell.value = null
    editingValue.value = ''
    drawAll()
  }

  function cancelEdit() {
    editingCell.value = null
    editingValue.value = ''
  }

  // ── Scrollbar drag ────────────────────────────────────────────────────────────

  function onThumbXDown(e) {
    const startX = e.clientX
    const startScroll = scrollLeft.value
    const c = coord.value
    const trackW = containerW.value - rowHeadWidth.value
    const thumbW = Math.max(40, (trackW * containerW.value) / c.totalWidth)
    const ratio = (c.totalWidth - containerW.value) / (trackW - thumbW)
    const move = me => {
      scrollLeft.value = Math.max(0, startScroll + (me.clientX - startX) * ratio)
      clampScroll()
      drawAll()
    }
    const up = () => {
      window.removeEventListener('mousemove', move)
      window.removeEventListener('mouseup', up)
    }
    window.addEventListener('mousemove', move)
    window.addEventListener('mouseup', up)
  }

  function onThumbYDown(e) {
    const startY = e.clientY
    const startScroll = scrollTop.value
    const c = coord.value
    const trackH = containerH.value - COL_HEAD_HEIGHT
    const thumbH = Math.max(40, (trackH * containerH.value) / c.totalHeight)
    const ratio = (c.totalHeight - containerH.value) / (trackH - thumbH)
    const move = me => {
      scrollTop.value = Math.max(0, startScroll + (me.clientY - startY) * ratio)
      clampScroll()
      drawAll()
    }
    const up = () => {
      window.removeEventListener('mousemove', move)
      window.removeEventListener('mouseup', up)
    }
    window.addEventListener('mousemove', move)
    window.addEventListener('mouseup', up)
  }

  // ── Lifecycle ─────────────────────────────────────────────────────────────────

  let ro = null

  onMounted(() => {
    const el = containerRef.value
    containerW.value = el.clientWidth
    containerH.value = el.clientHeight
    buildCoord()
    drawAll()
    ro = new ResizeObserver(([entry]) => {
      containerW.value = entry.contentRect.width
      containerH.value = entry.contentRect.height
      if (coord.value) {
        coord.value.containerWidth = containerW.value
        coord.value.containerHeight = containerH.value
      }
      clampScroll()
      drawAll()
    })
    ro.observe(el)
  })

  onBeforeUnmount(() => ro?.disconnect())

  watch(
    [
      () => props.fields,
      () => props.records,
      () => props.columnWidthMap,
      () => props.frozenCols,
      () => props.rowHeight,
    ],
    () => {
      buildCoord()
      clampScroll()
      drawAll()
    },
    { deep: true }
  )

  watch([() => props.activeCell, () => props.selectedRecords], () => drawAll())

  // expose for parent use
  defineExpose({
    drawAll,
    scrollTo: (x, y) => {
      scrollLeft.value = x
      scrollTop.value = y
      clampScroll()
      drawAll()
    },
  })
</script>

<style scoped>
  .grid-canvas-wrap {
    position: relative;
    width: 100%;
    height: 100%;
    overflow: hidden;
    background: #fff;
    border: 1px solid #e5e7eb;
    border-radius: 8px;
    user-select: none;
  }
  .grid-canvas {
    display: block;
    position: absolute;
    top: 0;
    left: 0;
  }
  .scrollbar-x-wrap {
    position: absolute;
    bottom: 0;
    left: 0;
    right: 0;
    height: 9px;
    background: rgba(148, 163, 184, 0.12);
  }
  .scrollbar-x-thumb {
    position: absolute;
    top: 1px;
    height: 7px;
    border-radius: 4px;
    background: rgba(100, 116, 139, 0.5);
    cursor: pointer;
    left: 0;
  }
  .scrollbar-y-wrap {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    width: 9px;
    background: rgba(148, 163, 184, 0.12);
  }
  .scrollbar-y-thumb {
    position: absolute;
    left: 1px;
    width: 7px;
    border-radius: 4px;
    background: rgba(100, 116, 139, 0.5);
    cursor: pointer;
    top: 0;
  }
  .cell-editor {
    position: absolute;
    z-index: 10;
    box-sizing: border-box;
    padding: 4px 8px;
    font-size: 13px;
    font-family: inherit;
    line-height: 1.5;
    border: none;
    border-radius: 0;
    background: rgba(255, 255, 255, 0.98);
    resize: none;
    overflow: hidden;
    outline: none;
    box-shadow: none;
  }
</style>
