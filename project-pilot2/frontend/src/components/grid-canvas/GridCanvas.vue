<template>
  <div ref="containerRef" class="grid-canvas" tabindex="0" @keydown="onKeyDown" @keyup="onKeyUp">
    <div ref="scrollerRef" class="grid-scroller" @scroll.passive="onScroll">
      <div :style="scrollSpacerStyle" />
    </div>
    <canvas
      ref="canvasRef"
      class="grid-render-layer"
      :width="canvasWidth"
      :height="canvasHeight"
      :style="canvasStyle"
    />
    <div
      class="grid-interaction-layer"
      :style="interactionStyle"
      @mousedown="onMouseDown"
      @mousemove="onMouseMove"
      @mouseleave="onMouseLeave"
      @mouseup="onMouseUp"
      @click="onClick"
      @dblclick="onDblClick"
      @contextmenu.prevent="onContextMenu"
      @wheel.prevent="onWheel"
    />
  </div>
</template>

<script setup lang="ts">
  import { ref, computed, watch, onMounted, onUnmounted, shallowRef, nextTick } from 'vue'
  import { uniqueId, merge } from 'lodash-es'
  import type { IGridTheme } from './configs'
  import {
    gridTheme,
    GRID_DEFAULT,
    DEFAULT_MOUSE_STATE,
    DEFAULT_DRAG_STATE,
    DEFAULT_COLUMN_RESIZE_STATE,
  } from './configs'
  import type {
    IGridColumn,
    ICell,
    ICellItem,
    IScrollState,
    IMouseState,
    IRowControlItem,
    IColumnStatistics,
    ICollaborator,
    ILinearRow,
    IGroupCollection,
    IDragState,
    IColumnResizeState,
    IColumnFreezeState,
    IActiveCellBound,
    ICellPosition,
  } from './interface'
  import { RegionType, DraggableType, SelectableType } from './interface'
  import type { ISpriteMap, CombinedSelection } from './managers'
  import { CoordinateManager, SpriteManager, ImageManager } from './managers'
  import { drawGrid } from './renderers'
  import { useCoordinate } from './composables/useCoordinate'
  import { useScroll } from './composables/useScroll'
  import { useSelection } from './composables/useSelection'
  import { useVisibleRegion } from './composables/useVisibleRegion'
  import { useColumnResize } from './composables/useColumnResize'
  import { useAutoScroll } from './composables/useAutoScroll'
  import { useKeyboard } from './composables/useKeyboard'
  import { checkRegion } from './utils/region'

  // ─── Props ───────────────────────────────────────────────────────────────────
  const props = withDefaults(
    defineProps<{
      columns: IGridColumn[]
      rowCount: number
      getCellContent: (cell: ICellItem) => ICell
      getLinearRow: (index: number) => ILinearRow
      theme?: Partial<IGridTheme>
      customIcons?: ISpriteMap
      rowControls?: IRowControlItem[]
      columnHeaderHeight?: number
      rowHeight?: number
      frozenColumnCount?: number
      columnStatistics?: IColumnStatistics | null
      groupCollection?: IGroupCollection | null
      collaborators?: ICollaborator[]
      searchCursor?: ICellItem | null
      draggable?: DraggableType
      selectable?: SelectableType
      isMultiSelectionEnable?: boolean
      isRowAppendEnable?: boolean
      isColumnAppendEnable?: boolean
      isColumnResizable?: boolean
      isColumnFreezable?: boolean
      isColumnHeaderMenuVisible?: boolean
      rowIndexVisible?: boolean
      isFillEnabled?: boolean
    }>(),
    {
      theme: () => ({}),
      rowControls: () => [],
      columnHeaderHeight: GRID_DEFAULT.columnHeaderHeight,
      rowHeight: GRID_DEFAULT.rowHeight,
      frozenColumnCount: 1,
      draggable: DraggableType.All,
      selectable: SelectableType.All,
      isMultiSelectionEnable: true,
      isRowAppendEnable: false,
      isColumnAppendEnable: false,
      isColumnResizable: true,
      isColumnFreezable: false,
      isColumnHeaderMenuVisible: false,
      rowIndexVisible: true,
      isFillEnabled: false,
    }
  )

  const emit = defineEmits<{
    selectionChanged: [selection: CombinedSelection]
    columnResize: [column: IGridColumn, newWidth: number, colIndex: number]
    rowAppend: []
    columnAppend: []
    columnHeaderClick: [colIndex: number, bounds: DOMRect]
    columnHeaderMenuClick: [colIndex: number, bounds: DOMRect]
    cellClick: [cell: ICellItem]
    rowExpand: [rowIndex: number]
    contextMenu: [selection: CombinedSelection, position: { x: number; y: number }]
  }>()

  // ─── Refs ─────────────────────────────────────────────────────────────────────
  const containerRef = ref<HTMLDivElement>()
  const canvasRef = ref<HTMLCanvasElement>()
  const scrollerRef = ref<HTMLDivElement>()
  const width = ref(0)
  const height = ref(0)
  const forceRenderFlag = ref(uniqueId('render_'))

  // ─── Managers ─────────────────────────────────────────────────────────────────
  const mergedTheme = computed<IGridTheme>(() => merge({}, gridTheme, props.theme))
  const spriteManager = shallowRef(new SpriteManager(props.customIcons))
  const imageManager = shallowRef(
    new ImageManager({
      onChange: () => {
        forceRenderFlag.value = uniqueId('render_')
      },
    })
  )

  // ─── Coordinate ───────────────────────────────────────────────────────────────
  const { coordInstance } = useCoordinate({
    columns: computed(() => props.columns),
    rowCount: computed(() => props.rowCount),
    rowHeight: computed(() => props.rowHeight),
    columnHeaderHeight: computed(() => props.columnHeaderHeight),
    frozenColumnCount: computed(() => props.frozenColumnCount),
    containerWidth: width,
    containerHeight: height,
  })

  // ─── Scroll ───────────────────────────────────────────────────────────────────
  const { scrollState, scrollTo, scrollBy, onScroll } = useScroll(scrollerRef)

  // ─── Visible Region ──────────────────────────────────────────────────────────
  const visibleRegion = useVisibleRegion({ coordInstance, scrollState })

  // ─── Selection ────────────────────────────────────────────────────────────────
  const {
    selection,
    activeCell,
    isSelecting,
    onCellClick: handleCellClick,
    onCellDragEnd,
    setActiveCell,
    updateSelection,
  } = useSelection({
    coordInstance,
    getLinearRow: props.getLinearRow,
    onSelectionChanged: sel => emit('selectionChanged', sel),
  })

  // ─── Column Resize ────────────────────────────────────────────────────────────
  const {
    columnResizeState,
    hoveredColumnResizeIndex,
    onColumnResizeStart,
    onColumnResizeChange,
    onColumnResizeEnd,
  } = useColumnResize({
    coordInstance,
    onColumnResize: (col, w, idx) => emit('columnResize', col, w, idx),
  })

  // ─── Auto Scroll ──────────────────────────────────────────────────────────────
  const { startAutoScroll, stopAutoScroll } = useAutoScroll(scrollBy, scrollState)

  // ─── Mouse / Interaction State ────────────────────────────────────────────────
  const mouseState = ref<IMouseState>({ ...DEFAULT_MOUSE_STATE })
  const dragState = ref<IDragState>({ ...DEFAULT_DRAG_STATE })
  const columnFreezeState = ref<IColumnFreezeState>({
    isFreezing: false,
    freezeColumnCount: props.frozenColumnCount,
  })
  const activeCellBound = ref<IActiveCellBound | null>(null)
  const hoverCellPosition = ref<ICellPosition | null>(null)

  // ─── Canvas Size ──────────────────────────────────────────────────────────────
  const dpr = window.devicePixelRatio || 1
  const canvasWidth = computed(() => Math.round(width.value * dpr))
  const canvasHeight = computed(() => Math.round(height.value * dpr))
  const canvasStyle = computed(() => ({
    position: 'absolute' as const,
    top: 0,
    left: 0,
    width: `${width.value}px`,
    height: `${height.value}px`,
    pointerEvents: 'none' as const,
    zIndex: 1,
  }))
  const interactionStyle = computed(() => ({
    position: 'absolute' as const,
    inset: '0',
    zIndex: 2,
    cursor: getCursor(),
  }))
  const scrollSpacerStyle = computed(() => ({
    width: `${coordInstance.value.totalWidth}px`,
    height: `${coordInstance.value.totalHeight}px`,
    pointerEvents: 'none' as const,
  }))

  function getCursor(): string {
    const t = mouseState.value.type
    if (t === RegionType.ColumnResizeHandler || t === RegionType.ColumnFreezeHandler)
      return 'col-resize'
    if (t === RegionType.RowHeaderDragHandler) return 'grab'
    return 'default'
  }

  // ─── Render ───────────────────────────────────────────────────────────────────
  function render() {
    const canvas = canvasRef.value
    if (!canvas || !width.value || !height.value) return
    const ctx = canvas.getContext('2d')
    if (!ctx) return
    ctx.save()
    ctx.scale(dpr, dpr)
    drawGrid(ctx, {
      theme: mergedTheme.value,
      width: width.value,
      height: height.value,
      columns: props.columns,
      columnHeaderHeight: props.columnHeaderHeight,
      getCellContent: props.getCellContent,
      getLinearRow: props.getLinearRow,
      rowControls: props.rowControls,
      imageManager: imageManager.value,
      spriteManager: spriteManager.value,
      coordInstance: coordInstance.value,
      scrollState: scrollState.value,
      mouseState: mouseState.value,
      dragState: dragState.value,
      columnResizeState: columnResizeState.value,
      columnFreezeState: columnFreezeState.value,
      selection: selection.value,
      isSelecting: isSelecting.value,
      activeCell: activeCell.value,
      activeCellBound: activeCellBound.value,
      hoverCellPosition: hoverCellPosition.value,
      hoveredColumnResizeIndex: hoveredColumnResizeIndex.value,
      forceRenderFlag: forceRenderFlag.value,
      visibleRegion: visibleRegion.value,
      columnStatistics: props.columnStatistics ?? null,
      groupCollection: props.groupCollection ?? null,
      collaborators: props.collaborators ?? [],
      searchCursor: props.searchCursor ?? null,
      rowIndexVisible: props.rowIndexVisible,
      isMultiSelectionEnable: props.isMultiSelectionEnable,
      isEditing: false,
      isFilling: false,
      isFillEnabled: props.isFillEnabled,
      isColumnFreezable: props.isColumnFreezable,
      isRowAppendEnable: props.isRowAppendEnable,
      isColumnAppendEnable: props.isColumnAppendEnable,
      isColumnHeaderMenuVisible: props.isColumnHeaderMenuVisible,
    })
    ctx.restore()
  }

  watch(
    [
      forceRenderFlag,
      selection,
      activeCell,
      isSelecting,
      mouseState,
      scrollState,
      columnResizeState,
      visibleRegion,
      width,
      height,
    ],
    () => nextTick(render),
    { deep: false }
  )

  // ─── Mouse Events ─────────────────────────────────────────────────────────────
  function getRegion(e: MouseEvent) {
    const rect = (e.currentTarget as HTMLElement).getBoundingClientRect()
    const x = e.clientX - rect.left
    const y = e.clientY - rect.top
    return checkRegion({
      x,
      y,
      theme: mergedTheme.value,
      height: height.value,
      columns: props.columns,
      scrollState: scrollState.value,
      dragState: dragState.value,
      selection: selection.value,
      isSelecting: isSelecting.value,
      columnResizeState: columnResizeState.value,
      coordInstance: coordInstance.value,
      columnStatistics: props.columnStatistics ?? null,
      isMultiSelectionEnable: props.isMultiSelectionEnable ?? true,
      getLinearRow: props.getLinearRow,
      rowControls: props.rowControls,
      isFreezing: columnFreezeState.value.isFreezing,
      isOutOfBounds: x < 0 || y < 0 || x > width.value || y > height.value,
      isColumnFreezable: props.isColumnFreezable ?? false,
      isColumnResizable: props.isColumnResizable ?? true,
      isColumnAppendEnable: props.isColumnAppendEnable ?? false,
      isColumnHeaderMenuVisible: props.isColumnHeaderMenuVisible ?? false,
      activeCell: activeCell.value,
      activeCellBound: activeCellBound.value,
      isFillEnabled: props.isFillEnabled,
      real2RowIndex: (i: number) => i,
      position: { x, y, rowIndex: 0, columnIndex: 0 },
    })
  }

  function onMouseMove(e: MouseEvent) {
    const region = getRegion(e)
    mouseState.value = { ...region, x: region.x ?? 0, y: region.y ?? 0, buttons: e.buttons }
    if (columnResizeState.value.isResizing) {
      onColumnResizeChange(e.clientX, props.columns)
    }
  }

  function onMouseDown(e: MouseEvent) {
    if (e.button !== 0) return
    const region = getRegion(e)
    if (region.type === RegionType.ColumnResizeHandler && region.columnIndex != null) {
      onColumnResizeStart(region.columnIndex, e.clientX, props.columns)
    }
  }

  function onMouseUp(_e: MouseEvent) {
    if (columnResizeState.value.isResizing) onColumnResizeEnd()
    stopAutoScroll()
    if (isSelecting.value) onCellDragEnd()
  }

  function onMouseLeave(_e: MouseEvent) {
    mouseState.value = { ...DEFAULT_MOUSE_STATE }
    stopAutoScroll()
  }

  function onClick(e: MouseEvent) {
    const region = getRegion(e)
    handleCellClick({ ...region, x: region.x ?? 0, y: region.y ?? 0, buttons: e.buttons }, e)
    if (region.type === RegionType.AppendRow) emit('rowAppend')
    if (region.type === RegionType.AppendColumn) emit('columnAppend')
    if (region.type === RegionType.ColumnHeader && region.columnIndex != null)
      emit(
        'columnHeaderClick',
        region.columnIndex,
        (e.currentTarget as HTMLElement).getBoundingClientRect()
      )
    if (region.type === RegionType.ColumnHeaderMenu && region.columnIndex != null)
      emit(
        'columnHeaderMenuClick',
        region.columnIndex,
        (e.currentTarget as HTMLElement).getBoundingClientRect()
      )
  }

  function onDblClick(e: MouseEvent) {
    const region = getRegion(e)
    if (
      (region.type === RegionType.Cell || region.type === RegionType.ActiveCell) &&
      region.rowIndex != null
    )
      emit('rowExpand', region.rowIndex)
  }

  function onContextMenu(e: MouseEvent) {
    emit('contextMenu', selection.value, { x: e.clientX, y: e.clientY })
  }

  function onWheel(e: WheelEvent) {
    scrollBy(e.deltaX, e.deltaY)
  }

  // ─── Keyboard ─────────────────────────────────────────────────────────────────
  const { onKeyDown, onKeyUp } = useKeyboard({
    selection,
    activeCell,
    coordInstance,
    scrollTo,
    setActiveCell,
    updateSelection,
    getLinearRow: props.getLinearRow,
  })

  // ─── Resize Observer ──────────────────────────────────────────────────────────
  let ro: ResizeObserver | null = null
  onMounted(() => {
    if (!containerRef.value) return
    ro = new ResizeObserver(entries => {
      const { width: w, height: h } = entries[0].contentRect
      width.value = w
      height.value = h
    })
    ro.observe(containerRef.value)
    const rect = containerRef.value.getBoundingClientRect()
    width.value = rect.width
    height.value = rect.height
    spriteManager.value.initialize(mergedTheme.value)
  })
  onUnmounted(() => ro?.disconnect())

  // ─── Expose ───────────────────────────────────────────────────────────────────
  defineExpose({
    scrollTo,
    scrollBy,
    setActiveCell,
    updateSelection,
    forceRender: () => {
      forceRenderFlag.value = uniqueId('render_')
    },
  })
</script>

<style scoped>
  .grid-canvas {
    position: relative;
    width: 100%;
    height: 100%;
    outline: none;
    overflow: hidden;
  }
  .grid-scroller {
    position: absolute;
    inset: 0;
    overflow: auto;
    z-index: 0;
  }
  .grid-render-layer {
    position: absolute;
    top: 0;
    left: 0;
    pointer-events: none;
    z-index: 1;
  }
  .grid-interaction-layer {
    position: absolute;
    inset: 0;
    z-index: 2;
  }
</style>
