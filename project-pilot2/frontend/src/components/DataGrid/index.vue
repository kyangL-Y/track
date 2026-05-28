<template>
  <div class="dg-root" :class="{ 'dg-root--classic': !props.workspaceStyle }">
    <!-- Toolbar -->
    <div class="dg-toolbar mb-4 flex flex-wrap items-start justify-between gap-3">
      <div class="dg-toolbar-main">
        <div v-if="props.workspaceStyle" class="dg-toolbar-context">
          <span class="dg-toolbar-context-kicker">Grid Workspace</span>
          <div class="dg-toolbar-context-title-row">
            <strong class="dg-toolbar-context-title">{{ gridWorkspaceTitle }}</strong>
            <span
              class="dg-toolbar-context-status"
              :class="`dg-toolbar-context-status--${gridStatusTone}`"
            >
              {{ gridStatusLabel }}
            </span>
          </div>
          <p class="dg-toolbar-context-desc">{{ toolbarWorkspaceDescription }}</p>
          <div class="dg-toolbar-context-pills">
            <span class="dg-toolbar-context-pill dg-toolbar-context-pill--primary">
              主列 {{ primaryColumnLabel }}
            </span>
            <span class="dg-toolbar-context-pill">第 {{ pageContextLabel }} 页</span>
            <span
              v-if="loadWarning"
              class="dg-toolbar-context-pill dg-toolbar-context-pill--warning"
            >
              快照 {{ fallbackSnapshotLabel }}
            </span>
            <span
              v-if="hasStoredViewState"
              class="dg-toolbar-context-pill dg-toolbar-context-pill--stored"
            >
              本地视图已保存
            </span>
            <span
              class="dg-toolbar-context-pill"
              :class="{
                'dg-toolbar-context-pill--active': selectedIds.size > 0 || hasActiveDataOps,
              }"
            >
              {{ toolbarContextStatusLabel }}
            </span>
          </div>
        </div>

        <div class="flex min-w-0 items-center gap-2">
          <slot name="toolbar-left-before"></slot>
          <slot name="toolbar-left-after"></slot>
        </div>
      </div>
      <div class="dg-toolbar-actions flex items-center gap-2 flex-wrap justify-end">
        <div ref="columnMenuRef" class="dg-column-menu">
          <button
            type="button"
            class="dg-chip rounded-lg border border-gray-200 px-3 py-1.5 text-xs font-medium text-gray-600 transition hover:bg-gray-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/50 dark:border-gray-700 dark:text-gray-300 dark:hover:bg-gray-800"
            :class="{ 'dg-chip--active': showColumnMenu }"
            data-test="datagrid-column-menu-trigger"
            :aria-expanded="showColumnMenu ? 'true' : 'false'"
            aria-haspopup="menu"
            @click="toggleColumnMenu"
          >
            列设置
            <span class="ml-1 text-[11px] text-gray-400 dark:text-gray-500">
              {{ visibleColumns.length }}/{{ available.columns.length }}
            </span>
          </button>

          <div
            v-if="showColumnMenu"
            class="dg-column-popover"
            role="menu"
            aria-label="列设置菜单"
            data-test="datagrid-column-menu"
          >
            <div class="dg-column-popover-head">
              <p class="dg-column-popover-title">显示列</p>
              <p class="dg-column-popover-subtitle">至少保留一列可见</p>
            </div>
            <p v-if="columnMenuHint" class="dg-column-popover-hint">{{ columnMenuHint }}</p>
            <div class="dg-column-list">
              <div
                v-for="(column, columnIdx) in available.columns"
                :key="`toggle-${column.index}`"
                class="dg-column-item"
                :class="{ 'dg-column-item--locked': isColumnLockVisible(column) }"
              >
                <div class="dg-column-item-main">
                  <input
                    type="checkbox"
                    class="h-3.5 w-3.5 rounded accent-brandColor cursor-pointer"
                    :checked="column.visibility !== false"
                    :disabled="isColumnLockVisible(column)"
                    :data-test="`datagrid-column-toggle-${column.index}`"
                    @change="toggleColumnVisibility(column.index)"
                  />
                  <span class="truncate">{{ column.label }}</span>
                  <span v-if="isColumnLockVisible(column)" class="dg-column-item-tag">保留</span>
                </div>
                <div class="dg-column-item-actions">
                  <div class="dg-column-move-actions">
                    <button
                      type="button"
                      class="dg-column-action-btn"
                      :disabled="columnIdx === 0"
                      :data-test="`datagrid-column-move-up-${column.index}`"
                      @click="moveColumn(column.index, 'up')"
                    >
                      上移
                    </button>
                    <button
                      type="button"
                      class="dg-column-action-btn"
                      :disabled="columnIdx === available.columns.length - 1"
                      :data-test="`datagrid-column-move-down-${column.index}`"
                      @click="moveColumn(column.index, 'down')"
                    >
                      下移
                    </button>
                  </div>
                  <label class="dg-column-width-wrap" :for="`dg-column-width-${column.index}`">
                    宽度
                    <input
                      :id="`dg-column-width-${column.index}`"
                      :value="getColumnWidthInputValue(column)"
                      class="dg-column-width-input"
                      inputmode="numeric"
                      type="number"
                      min="80"
                      max="640"
                      step="10"
                      :data-test="`datagrid-column-width-${column.index}`"
                      @change="setColumnWidth(column.index, Number($event.target.value))"
                    />
                  </label>
                </div>
              </div>
            </div>
          </div>
        </div>

        <button
          v-if="hasStoredViewState"
          type="button"
          class="dg-chip rounded-lg border border-gray-200 px-3 py-1.5 text-xs font-medium text-gray-600 transition hover:bg-gray-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/50 dark:border-gray-700 dark:text-gray-300 dark:hover:bg-gray-800"
          :class="{ 'dg-chip--stored': props.workspaceStyle }"
          @click="clearLocalViewState"
        >
          重置本地视图
        </button>
        <slot name="toolbar-right-before"></slot>
        <slot name="toolbar-right-after"></slot>
      </div>
    </div>

    <!-- Batch Actions Bar -->
    <Transition name="batch-fade">
      <div v-if="selectedIds.size > 0" class="dg-batchbar mb-2 rounded-lg px-4 py-2 text-sm">
        <div class="dg-batchbar-main">
          <span class="dg-batchbar-pill">批量模式</span>
          <span class="dg-batchbar-count" aria-live="polite">{{ selectedIds.size }}</span>
          <div class="dg-batchbar-copy">
            <p class="dg-batchbar-title">已选 {{ selectedIds.size }} 项</p>
            <p class="dg-batchbar-desc">{{ batchSelectionHint }}</p>
          </div>
        </div>
        <div class="dg-batchbar-actions">
          <button
            type="button"
            class="dg-batchbar-btn dg-batchbar-btn--danger dg-batchbar-btn--primary"
            @click="executeBatchAction('delete')"
          >
            批量删除
          </button>
          <button
            type="button"
            class="dg-batchbar-btn dg-batchbar-btn--recover"
            @click="selectedIds = new Set()"
          >
            取消选择
          </button>
        </div>
      </div>
    </Transition>

    <!-- Table -->
    <div
      class="dg-table-shell overflow-x-auto rounded-2xl border border-gray-100 bg-white shadow-lg shadow-gray-200/50 dark:border-gray-800 dark:bg-gray-900 dark:shadow-gray-900/30"
    >
      <div
        v-if="props.workspaceStyle"
        class="dg-canvas-head border-b border-gray-100 px-6 py-4 dark:border-gray-800"
      >
        <div class="dg-canvas-copy">
          <p class="dg-canvas-kicker">Workspace Grid</p>
          <div class="dg-canvas-title-row">
            <h3 class="dg-canvas-title">{{ gridWorkspaceTitle }}</h3>
            <span class="dg-canvas-status" :class="`dg-canvas-status--${gridStatusTone}`">
              {{ gridStatusLabel }}
            </span>
          </div>
          <p class="dg-canvas-desc">{{ gridWorkspaceDescription }}</p>
        </div>
        <div class="dg-canvas-metrics">
          <article
            v-for="metric in gridWorkspaceMetrics"
            :key="metric.label"
            class="dg-canvas-metric"
          >
            <span class="dg-canvas-metric-label">{{ metric.label }}</span>
            <strong class="dg-canvas-metric-value">{{ metric.value }}</strong>
            <span class="dg-canvas-metric-hint">{{ metric.hint }}</span>
          </article>
        </div>
      </div>

      <slot
        name="header"
        :is-loading="isLoading"
        :available="available"
        :applied="applied"
        :select-all="selectAll"
        :sort="sort"
        :perform-action="performAction"
      >
        <slot
          name="controls"
          :search-text="searchText"
          :handle-search="handleSearch"
          :clear-search="clearSearch"
          :pagination-options="paginationOptions"
          :pagination="applied.pagination"
          :total-pages="totalPages"
          :change-page="changePage"
          :can-prev="canPrevPage"
          :can-next="canNextPage"
        >
          <div
            class="dg-controls flex items-center justify-between gap-4 border-b border-gray-100 px-6 py-3 text-sm dark:border-gray-800"
          >
            <div class="flex flex-1 items-center gap-2 max-w-md">
              <input
                v-model="searchText"
                type="search"
                data-test="datagrid-search-input"
                class="dg-search-input flex-1 rounded-xl border border-gray-200 px-3 py-2 text-sm text-gray-600 focus:border-brandColor focus:outline-none focus:ring-2 focus:ring-brandColor/40 dark:border-gray-700 dark:bg-gray-900 dark:text-gray-200"
                placeholder="搜索记录"
                aria-label="搜索记录"
                @keyup.enter="handleSearch"
              />
              <button
                type="button"
                class="dg-search-btn rounded-xl bg-brandColor px-4 py-2 text-xs font-semibold text-white transition hover:brightness-110 focus:outline-none focus:ring-2 focus:ring-brandColor/50"
                data-test="datagrid-search-btn"
                @click="handleSearch"
              >
                搜索
              </button>
              <button
                v-if="searchText"
                type="button"
                class="dg-chip rounded-xl border border-gray-200 px-3 py-2 text-xs text-gray-500 transition hover:border-gray-400 focus:outline-none focus:ring-2 focus:ring-brandColor/40 dark:border-gray-700 dark:text-gray-400"
                data-test="datagrid-clear-search"
                @click="clearSearch"
              >
                清除
              </button>
              <span v-if="hasActiveDataOps" class="dg-controls-state">
                {{ controlsStateLabel }}
              </span>
            </div>
            <div
              class="dg-pagination flex items-center gap-2 text-xs text-gray-500 dark:text-gray-400"
            >
              <span>每页</span>
              <select
                v-model.number="applied.pagination.perPage"
                data-test="datagrid-page-size"
                class="dg-page-size rounded-lg border border-gray-200 bg-white px-2 py-1 text-xs focus:border-brandColor focus:outline-none focus:ring-2 focus:ring-brandColor/40 dark:border-gray-700 dark:bg-gray-900"
                aria-label="选择每页条数"
                @change="changePerPageOption(Number($event.target.value))"
              >
                <option v-for="option in paginationOptions" :key="option" :value="option">
                  {{ option }}
                </option>
              </select>
              <button
                type="button"
                class="dg-chip rounded-lg border border-gray-200 px-3 py-1 text-xs font-medium transition hover:border-gray-400 focus:outline-none focus:ring-2 focus:ring-brandColor/40 dark:border-gray-700"
                :disabled="!canPrevPage"
                data-test="datagrid-prev-page"
                @click="changePage(applied.pagination.page - 1)"
              >
                上一页
              </button>
              <button
                type="button"
                class="dg-chip rounded-lg border border-gray-200 px-3 py-1 text-xs font-medium transition hover:border-gray-400 focus:outline-none focus:ring-2 focus:ring-brandColor/40 dark:border-gray-700"
                :disabled="!canNextPage"
                data-test="datagrid-next-page"
                @click="changePage(applied.pagination.page + 1)"
              >
                下一页
              </button>
              <span class="text-xs text-gray-400">
                第 {{ applied.pagination.page }} / {{ totalPages }} 页
              </span>
            </div>
          </div>
        </slot>

        <div
          v-if="props.workspaceStyle && visibleColumns.length"
          class="dg-header-context border-b border-gray-100 px-6 py-2.5"
        >
          <span class="dg-header-context-chip dg-header-context-chip--primary">
            <span class="dg-header-context-chip-dot" aria-hidden="true"></span>
            <span class="dg-header-context-chip-label">主键列</span>
            <strong class="dg-header-context-chip-value">{{ primaryColumnLabel }}</strong>
          </span>
          <span
            class="dg-header-context-chip"
            :class="{ 'dg-header-context-chip--active-sort': Boolean(applied.sort.column) }"
          >
            <span class="dg-header-context-chip-dot" aria-hidden="true"></span>
            <span class="dg-header-context-chip-label">排序</span>
            <strong class="dg-header-context-chip-value">{{ sortedColumnLabel }}</strong>
          </span>
          <span class="dg-header-context-chip dg-header-context-chip--actions">
            <span class="dg-header-context-chip-dot" aria-hidden="true"></span>
            <span class="dg-header-context-chip-label">操作</span>
            <strong class="dg-header-context-chip-value">{{ rowActionCount }} 项</strong>
          </span>
          <span class="dg-header-context-chip dg-header-context-chip--page">
            <span class="dg-header-context-chip-dot" aria-hidden="true"></span>
            <span class="dg-header-context-chip-label">页码</span>
            <strong class="dg-header-context-chip-value">{{ pageContextLabel }}</strong>
          </span>
          <span
            class="dg-header-context-chip"
            :class="{ 'dg-header-context-chip--selection': selectedIds.size > 0 }"
          >
            <span class="dg-header-context-chip-dot" aria-hidden="true"></span>
            <span class="dg-header-context-chip-label">状态</span>
            <strong class="dg-header-context-chip-value">{{ selectionContextLabel }}</strong>
          </span>
        </div>

        <div
          v-if="visibleColumns.length"
          class="dg-header-row grid items-center border-b border-gray-100 bg-gradient-to-r from-gray-50 to-gray-50/80 px-6 py-3.5 text-sm dark:border-gray-800 dark:bg-gray-900/80"
          :style="tableGridStyle"
        >
          <div
            class="dg-header-check dg-sticky-check flex items-center justify-center"
            data-test="datagrid-sticky-check-header"
          >
            <input
              type="checkbox"
              :checked="allSelected"
              class="h-3.5 w-3.5 rounded accent-brandColor cursor-pointer"
              @change="toggleSelectAll"
            />
          </div>
          <div
            v-for="(column, columnIdx) in visibleColumns"
            :key="column.index"
            class="dg-header-cell font-medium text-gray-500 dark:text-gray-400"
            :class="{
              'dg-sticky-first-col': columnIdx === 0,
              'dg-header-cell--primary': columnIdx === 0,
              'dg-header-cell--sortable': column.sortable,
              'dg-header-cell--sorted': applied.sort.column === column.index,
            }"
            :data-test="columnIdx === 0 ? 'datagrid-sticky-first-header' : null"
            :aria-sort="column.sortable ? getAriaSort(column) : null"
            :style="[
              { textAlign: column.align || 'left' },
              columnIdx === 0 ? { left: '40px' } : null,
            ]"
          >
            <slot
              name="header-cell"
              :column="column"
              :column-index="columnIdx"
              :sort="sort"
              :applied="applied"
            >
              <button
                v-if="column.sortable"
                type="button"
                class="dg-sort-trigger inline-flex min-h-[36px] items-center gap-1.5 rounded-xl px-2 py-1 transition-colors duration-200 hover:bg-white hover:text-brandColor hover:shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70 dark:hover:bg-gray-800"
                :class="{
                  'dg-sort-trigger--active': applied.sort.column === column.index,
                  'dg-sort-trigger--primary': columnIdx === 0,
                }"
                :aria-label="`按${column.label}排序`"
                @click="sort(column)"
              >
                <span v-if="columnIdx === 0" class="dg-primary-key-pill" aria-hidden="true"></span>
                <span class="dg-header-label-stack">
                  <span class="dg-header-label-text truncate">{{ column.label }}</span>
                  <span
                    v-if="getColumnMetaLabel(column, columnIdx)"
                    class="dg-header-label-meta"
                    :data-meta="getColumnMetaLabel(column, columnIdx)"
                    :class="{
                      'dg-header-label-meta--active': applied.sort.column === column.index,
                    }"
                  ></span>
                </span>
                <i
                  v-if="applied.sort.column === column.index"
                  class="dg-sort-trigger-icon"
                  :class="applied.sort.order === 'asc' ? 'icon-arrow-down' : 'icon-arrow-up'"
                ></i>
              </button>
              <span
                v-else
                class="dg-header-label inline-flex min-h-[36px] items-center gap-1.5 px-2 py-1"
              >
                <span v-if="columnIdx === 0" class="dg-primary-key-pill" aria-hidden="true"></span>
                <span class="dg-header-label-stack">
                  <span class="dg-header-label-text truncate">{{ column.label }}</span>
                  <span
                    v-if="getColumnMetaLabel(column, columnIdx)"
                    class="dg-header-label-meta"
                    :data-meta="getColumnMetaLabel(column, columnIdx)"
                  ></span>
                </span>
              </span>
            </slot>
          </div>
          <div
            class="dg-header-cell dg-header-cell--actions text-right font-medium text-gray-500 dark:text-gray-400"
          >
            <span class="dg-header-actions-label">
              <span class="dg-header-actions-icon" aria-hidden="true"></span>
              <span>操作</span>
            </span>
          </div>
        </div>
      </slot>

      <slot
        name="body"
        :is-loading="isLoading"
        :available="available"
        :applied="applied"
        :select-all="selectAll"
        :sort="sort"
        :perform-action="performAction"
      >
        <div
          v-if="isLoading"
          role="status"
          class="dg-state dg-state--loading px-6 py-10 text-center text-sm text-gray-500"
        >
          <div class="dg-state-stack inline-flex items-center gap-3">
            <span
              class="h-4 w-4 animate-spin rounded-full border-2 border-brandColor border-t-transparent"
            ></span>
            <div class="text-left">
              <p class="dg-state-title">正在同步工作区</p>
              <p class="dg-state-subtitle">正在获取最新记录与字段配置，请稍候。</p>
            </div>
          </div>
        </div>
        <div
          v-if="loadWarning && !isLoading"
          class="dg-warning border-b border-amber-200 bg-amber-50 px-6 py-3 text-sm text-amber-700 dark:border-amber-800/60 dark:bg-amber-900/20 dark:text-amber-200"
        >
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="space-y-1">
              <div class="flex flex-wrap items-center gap-2">
                <span
                  class="inline-flex items-center rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-medium text-amber-700 dark:bg-amber-900/40 dark:text-amber-200"
                >
                  本地快照
                </span>
                <span
                  v-if="fallbackSnapshotFreshnessLabel"
                  class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium"
                  :class="fallbackSnapshotFreshnessClass"
                >
                  {{ fallbackSnapshotFreshnessLabel }}
                </span>
                <p>{{ loadWarning }}</p>
              </div>
              <p
                v-if="fallbackSnapshotLabel"
                class="text-xs text-amber-600/90 dark:text-amber-200/80"
              >
                最近成功同步：{{ fallbackSnapshotLabel }}
              </p>
              <p
                v-if="fallbackSnapshotAgeLabel"
                class="text-xs text-amber-600/90 dark:text-amber-200/80"
              >
                数据时效：{{ fallbackSnapshotAgeLabel }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <button
                type="button"
                class="rounded-lg border border-amber-300 px-3 py-1.5 text-xs font-medium transition hover:bg-amber-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-amber-300 dark:border-amber-700 dark:hover:bg-amber-900/30"
                @click="retry"
              >
                重新加载
              </button>
              <button
                v-if="hasStoredViewState"
                type="button"
                class="rounded-lg border border-amber-300 px-3 py-1.5 text-xs font-medium transition hover:bg-amber-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-amber-300 dark:border-amber-700 dark:hover:bg-amber-900/30"
                @click="clearLocalViewState"
              >
                清除本地视图
              </button>
            </div>
          </div>
        </div>
        <div
          v-if="!isLoading && loadError"
          role="alert"
          class="dg-state dg-state--error px-6 py-10 text-center text-sm text-red-500 dark:text-red-300"
        >
          <p class="dg-state-title">数据加载失败</p>
          <p class="dg-state-subtitle">暂时无法连接服务，稍后可重试。</p>
          <p class="mb-3">{{ loadError }}</p>
          <div class="flex flex-wrap items-center justify-center gap-2">
            <button
              type="button"
              class="rounded-xl border border-red-200 bg-red-50 px-4 py-2 text-sm font-medium text-red-600 transition-all duration-200 hover:bg-red-100 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-red-300 dark:border-red-700 dark:bg-red-900/20 dark:text-red-300 dark:hover:bg-red-900/40"
              @click="retry"
            >
              重试
            </button>
            <button
              v-if="hasStoredViewState"
              type="button"
              class="rounded-xl border border-red-200 bg-white px-4 py-2 text-sm font-medium text-red-600 transition-all duration-200 hover:bg-red-50 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-red-300 dark:border-red-700 dark:bg-gray-900 dark:text-red-300 dark:hover:bg-red-900/20"
              @click="clearLocalViewState"
            >
              清除本地视图
            </button>
          </div>
        </div>
        <slot
          v-else-if="!isLoading && !available.records.length"
          name="empty-state"
          :is-loading="isLoading"
          :available="available"
        >
          <div class="dg-state dg-empty px-6 py-12 text-center text-sm text-gray-400">
            <div class="dg-empty-icon mb-2 text-3xl opacity-50">📋</div>
            <p class="dg-state-title">暂无数据</p>
            <p class="dg-state-subtitle">可以调整筛选条件，或创建一条新记录开始。</p>
          </div>
        </slot>
        <div
          v-for="record in available.records"
          v-else
          :key="record.id"
          class="dg-row grid items-center border-b border-gray-100 px-6 py-4 transition-colors duration-200 hover:bg-gradient-to-r hover:from-gray-50 hover:to-transparent dark:border-gray-800 dark:hover:from-gray-800/50 dark:hover:to-transparent"
          :class="{
            'dg-row-selected bg-blue-50/50 dark:bg-blue-900/10': selectedIds.has(record.id),
            'dg-row-editing': editingCell?.recordId === record.id,
          }"
          :style="tableGridStyle"
        >
          <div
            class="dg-cell dg-cell-check dg-sticky-check flex items-center justify-center"
            data-test="datagrid-sticky-check-cell"
          >
            <input
              type="checkbox"
              :checked="selectedIds.has(record.id)"
              class="h-3.5 w-3.5 rounded accent-brandColor cursor-pointer"
              @change="toggleSelect(record.id)"
            />
          </div>
          <div
            v-for="(column, columnIdx) in visibleColumns"
            :key="column.index"
            class="dg-cell truncate pr-3 text-sm text-gray-800 dark:text-gray-300"
            :class="{
              'dg-sticky-first-col': columnIdx === 0,
              'dg-cell--primary': columnIdx === 0,
              'dg-cell--editing':
                editingCell?.recordId === record.id && editingCell?.columnIndex === column.index,
            }"
            :data-test="columnIdx === 0 ? 'datagrid-sticky-first-cell' : null"
            :style="[
              { textAlign: column.align || 'left' },
              columnIdx === 0 ? { left: '40px' } : null,
            ]"
            @dblclick="startEditing(record, column)"
          >
            <slot
              name="cell"
              :record="record"
              :column="column"
              :is-editing="
                editingCell?.recordId === record.id && editingCell?.columnIndex === column.index
              "
              :start-editing="() => startEditing(record, column)"
              :save-editing="() => saveEditing(record)"
              :editing-value="editingValue"
            >
              <template
                v-if="
                  editingCell?.recordId === record.id && editingCell?.columnIndex === column.index
                "
              >
                <input
                  v-model="editingValue"
                  class="dg-inline-input w-full rounded border border-blue-400 bg-white dark:bg-gray-800 px-1.5 py-0.5 text-sm outline-none focus:ring-2 focus:ring-blue-300"
                  autofocus
                  @blur="saveEditing(record)"
                  @keydown="handleEditKeydown($event, record)"
                />
              </template>
              <template v-else>
                {{ record[column.index] }}
              </template>
            </slot>
          </div>
          <div
            class="dg-cell dg-actions flex items-center justify-end gap-2"
            :class="{
              'dg-actions--highlight':
                selectedIds.has(record.id) || editingCell?.recordId === record.id,
            }"
          >
            <slot name="actions" :record="record" :actions="record.actions || available.actions">
              <button
                v-for="action in record.actions || available.actions"
                :key="action.title"
                type="button"
                class="dg-action-btn inline-flex min-h-[36px] min-w-[36px] items-center justify-center rounded-xl text-gray-400 transition-shadow duration-200 hover:bg-white hover:text-brandColor hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70 dark:hover:bg-gray-700"
                :class="{
                  'dg-action-btn--danger': action.method === 'DELETE',
                  'dg-action-btn--hot':
                    selectedIds.has(record.id) || editingCell?.recordId === record.id,
                }"
                :title="action.title"
                :aria-label="getActionAriaLabel(action, record)"
                @click="performAction(action, record)"
              >
                <span :class="action.icon"></span>
              </button>
            </slot>
          </div>
        </div>
      </slot>
    </div>
  </div>
</template>

<script setup>
  import { computed, ref, reactive, watch, onMounted, onUnmounted, useAttrs } from 'vue'
  import { useRouter } from 'vue-router'
  import request from '@/utils/request'

  const props = defineProps({
    src: {
      type: String,
      required: true,
    },
    includeColumns: {
      type: Array,
      default: () => [],
    },
    columns: {
      type: Array,
      default: () => [],
    },
    excludeColumns: {
      type: Array,
      default: () => [],
    },
    columnLabels: {
      type: Object,
      default: () => ({}),
    },
    sortableColumns: {
      type: Array,
      default: () => ['id', 'name', 'createdAt'],
    },
    columnSchema: {
      type: Array,
      default: () => [],
    },
    isMultiRow: {
      type: Boolean,
      default: false,
    },
    requestParams: {
      type: Object,
      default: () => ({}),
    },
    recordFilter: {
      type: Function,
      default: null,
    },
    workspaceStyle: {
      type: Boolean,
      default: false,
    },
    detailRouteBuilder: {
      type: Function,
      default: null,
    },
    editRouteBuilder: {
      type: Function,
      default: null,
    },
  })

  const emit = defineEmits(['edit', 'view', 'delete', 'batch-action', 'inline-save'])
  const attrs = useAttrs()
  const router = useRouter()

  const isLoading = ref(false)
  const loadError = ref('')
  const loadWarning = ref('')
  const fallbackSnapshotUpdatedAt = ref('')
  const viewStateVersion = ref(0)
  const selectedIds = ref(new Set())
  const editingCell = ref(null) // { recordId, columnIndex }
  const editingValue = ref('')
  const showColumnMenu = ref(false)
  const columnMenuHint = ref('')
  const columnMenuRef = ref(null)

  const allSelected = computed(
    () => available.records.length > 0 && available.records.every(r => selectedIds.value.has(r.id))
  )

  function toggleSelectAll() {
    if (allSelected.value) {
      selectedIds.value = new Set()
    } else {
      selectedIds.value = new Set(available.records.map(r => r.id))
    }
  }

  function toggleSelect(id) {
    const s = new Set(selectedIds.value)
    if (s.has(id)) s.delete(id)
    else s.add(id)
    selectedIds.value = s
  }

  function startEditing(record, column) {
    editingCell.value = { recordId: record.id, columnIndex: column.index }
    editingValue.value = record[column.index] ?? ''
  }

  function cancelEditing() {
    editingCell.value = null
    editingValue.value = ''
  }

  async function saveEditing(record) {
    if (!editingCell.value) return
    const { columnIndex } = editingCell.value
    const oldVal = record[columnIndex]
    if (String(editingValue.value) !== String(oldVal ?? '')) {
      record[columnIndex] = editingValue.value
      emit('inline-save', { id: record.id, field: columnIndex, value: editingValue.value })
    }
    editingCell.value = null
    editingValue.value = ''
  }

  function handleEditKeydown(e, record) {
    if (e.key === 'Enter') {
      e.preventDefault()
      saveEditing(record)
    } else if (e.key === 'Escape') cancelEditing()
  }

  function executeBatchAction(action) {
    emit('batch-action', { action, ids: [...selectedIds.value] })
  }

  function clearSelection() {
    selectedIds.value = new Set()
  }

  function normalizeColumnWidthValue(rawWidth, fallbackWidth = '140px') {
    if (typeof rawWidth === 'number' && Number.isFinite(rawWidth)) {
      return `${Math.min(640, Math.max(80, rawWidth))}px`
    }

    if (typeof rawWidth === 'string' && rawWidth.trim()) {
      const normalized = rawWidth.trim()
      if (normalized.startsWith('minmax(')) {
        return normalized
      }

      const pxMatch = rawWidth.match(/(\d+)\s*px/i)
      if (pxMatch) {
        const widthPx = Number(pxMatch[1])
        if (Number.isFinite(widthPx)) {
          return `${Math.min(640, Math.max(80, widthPx))}px`
        }
      }
    }

    return fallbackWidth
  }

  function getColumnWidthInputValue(column) {
    if (typeof column?.width === 'number' && Number.isFinite(column.width)) {
      return Number.parseInt(`${column.width}`, 10)
    }

    if (typeof column?.width === 'string' && column.width.trim()) {
      const pxMatch = column.width.match(/(\d+)\s*px/i)
      if (pxMatch) {
        return Number.parseInt(pxMatch[1], 10)
      }
    }

    return 140
  }

  function getVisibleColumnCount() {
    return available.columns.filter(column => column.visibility !== false).length
  }

  function isColumnLockVisible(column) {
    return column?.visibility !== false && getVisibleColumnCount() <= 1
  }

  function toggleColumnMenu() {
    showColumnMenu.value = !showColumnMenu.value
    if (showColumnMenu.value) {
      columnMenuHint.value = ''
    }
  }

  function closeColumnMenu() {
    showColumnMenu.value = false
  }

  function toggleColumnVisibility(columnIndex) {
    const targetColumn = available.columns.find(column => column.index === columnIndex)
    if (!targetColumn) return

    if (isColumnLockVisible(targetColumn)) {
      columnMenuHint.value = '至少保留 1 列可见'
      window.$toast?.warning?.('至少保留 1 列可见')
      return
    }

    targetColumn.visibility = targetColumn.visibility === false
    columnMenuHint.value = ''
    updateDatagrids()
    updateExportComponent()
  }

  function moveColumn(columnIndex, direction) {
    const currentIndex = available.columns.findIndex(column => column.index === columnIndex)
    if (currentIndex < 0) return

    const targetIndex = direction === 'up' ? currentIndex - 1 : currentIndex + 1
    if (targetIndex < 0 || targetIndex >= available.columns.length) return

    const nextColumns = available.columns.slice()
    const [moving] = nextColumns.splice(currentIndex, 1)
    nextColumns.splice(targetIndex, 0, moving)
    available.columns = nextColumns
    columnMenuHint.value = ''
    updateDatagrids()
    updateExportComponent()
  }

  function setColumnWidth(columnIndex, rawWidth) {
    const targetColumn = available.columns.find(column => column.index === columnIndex)
    if (!targetColumn) return

    if (!Number.isFinite(rawWidth) || rawWidth <= 0) {
      columnMenuHint.value = '列宽请输入 80-640 之间的数字'
      return
    }

    targetColumn.width = normalizeColumnWidthValue(rawWidth, targetColumn.width || '140px')
    columnMenuHint.value = ''
    updateDatagrids()
    updateExportComponent()
  }

  function getColumnStateMap(columns = []) {
    return new Map(
      columns
        .filter(column => column && column.index)
        .map((column, order) => [
          column.index,
          {
            visibility: column.visibility !== false,
            width: column.width,
            order,
          },
        ])
    )
  }

  function applyColumnOrder(columns = [], stateMap = new Map()) {
    return columns
      .map((column, index) => ({
        ...column,
        _order: stateMap.has(column.index) ? stateMap.get(column.index).order : index,
      }))
      .sort((left, right) => left._order - right._order)
      .map(({ _order, ...column }) => column)
  }

  const available = reactive({
    id: null,
    columns: [],
    actions: [],
    massActions: [],
    records: [],
    meta: {},
  })

  const applied = reactive({
    massActions: {
      meta: {
        mode: 'none',
        action: null,
      },
      indices: [],
      value: null,
    },
    pagination: {
      page: 1,
      perPage: 10,
    },
    sort: {
      column: null,
      order: null,
    },
    filters: {
      columns: [
        {
          index: 'all',
          value: [],
        },
      ],
    },
    savedFilterId: null,
  })

  const searchText = ref('')
  const paginationOptions = [10, 20, 50, 100]
  const totalPages = computed(() => Math.max(available.meta.last_page || 1, 1))
  const canPrevPage = computed(() => applied.pagination.page > 1)
  const canNextPage = computed(() => applied.pagination.page < totalPages.value)

  function handleSearch() {
    applied.pagination.page = 1
    search({
      columns: [
        {
          index: 'all',
          value: searchText.value.trim() ? [searchText.value.trim()] : [],
        },
      ],
    })
  }

  function clearSearch() {
    if (!searchText.value) return
    searchText.value = ''
    handleSearch()
  }

  const DATAGRID_CACHE_LIMIT = 20
  const DATAGRID_CACHE_TTL_MS = 7 * 24 * 60 * 60 * 1000
  const SNAPSHOT_STALE_THRESHOLD_MS = 6 * 60 * 60 * 1000

  // 按字段语义给列设置合适宽度
  const columnWidthMap = {
    id: '60px',
    name: 'minmax(140px, 2fr)',
    title: 'minmax(140px, 2fr)',
    subject: 'minmax(140px, 2fr)',
    emails: 'minmax(160px, 1.5fr)',
    contact_numbers: '130px',
    contactNumbers: '130px',
    status: '90px',
    type: '100px',
    sku: '100px',
    price: '90px',
    quantity: '80px',
    budget: '100px',
    actualCost: '100px',
    subTotal: '100px',
    grandTotal: '110px',
    discountAmount: '100px',
    discountPercent: '80px',
    discountRate: '80px',
    taxAmount: '90px',
    adjustmentAmount: '100px',
    healthScore: '100px',
    health_score: '100px',
    riskCount: '80px',
    startDate: '110px',
    endDate: '110px',
    expiredAt: '110px',
    createdAt: '110px',
    updatedAt: '110px',
    organization: 'minmax(120px, 1fr)',
    organizationId: 'minmax(120px, 1fr)',
    clientId: 'minmax(120px, 1fr)',
    billingAddress: 'minmax(140px, 1.5fr)',
    shippingAddress: 'minmax(140px, 1.5fr)',
    description: 'minmax(140px, 2fr)',
    leadValue: '100px',
    creatorUserId: '100px',
  }

  function normalizeColumnDefinition(column) {
    if (!column || typeof column !== 'object') return null
    const columnIndex = column.index || column.key
    if (!columnIndex) return null

    return {
      ...column,
      key: columnIndex,
      index: columnIndex,
      label: column.label || props.columnLabels[columnIndex] || getColumnLabel(columnIndex),
      sortable:
        typeof column.sortable === 'boolean'
          ? column.sortable
          : props.sortableColumns.includes(columnIndex),
      width:
        typeof column.width === 'number'
          ? `${column.width}px`
          : column.width || columnWidthMap[columnIndex] || 'minmax(100px, 1fr)',
      align: ['left', 'center', 'right'].includes(column.align) ? column.align : 'left',
      visibility: column.visibility !== false,
      editable: Boolean(column.editable),
      cellSlot: column.cellSlot ?? null,
    }
  }

  const normalizedColumnSchema = computed(() => {
    const rawSchema =
      Array.isArray(props.columns) && props.columns.length > 0 ? props.columns : props.columnSchema

    if (!Array.isArray(rawSchema) || !rawSchema.length) {
      return []
    }

    return rawSchema.map(schema => normalizeColumnDefinition(schema)).filter(Boolean)
  })

  const visibleColumns = computed(() =>
    available.columns.filter(column => column.visibility !== false)
  )
  const totalRecordCount = computed(() => available.meta.total || available.records.length || 0)
  const primaryColumnLabel = computed(() => visibleColumns.value[0]?.label || '未设置')
  const sortedColumnLabel = computed(() => {
    if (!applied.sort.column || !applied.sort.order) return '未排序'

    const sortedColumn =
      visibleColumns.value.find(column => column.index === applied.sort.column) ||
      available.columns.find(column => column.index === applied.sort.column)

    if (!sortedColumn) return '未排序'

    const orderLabel = applied.sort.order === 'desc' ? '降序' : '升序'
    return `${sortedColumn.label} ${orderLabel}`
  })
  const rowActionCount = computed(() => {
    const rowActionSet = available.records.find(
      record => Array.isArray(record?.actions) && record.actions.length > 0
    )?.actions
    return (rowActionSet || available.actions || []).length
  })
  const pageContextLabel = computed(() => `${applied.pagination.page} / ${totalPages.value}`)
  const selectionContextLabel = computed(() => {
    if (selectedIds.value.size > 0) {
      return `已选 ${selectedIds.value.size} 项`
    }
    if (loadWarning.value) {
      return '快照模式'
    }
    return gridStatusLabel.value
  })
  const batchSelectionHint = computed(() => {
    if (!selectedIds.value.size) return '请选择记录进入批量操作态'

    const total = totalRecordCount.value || selectedIds.value.size
    const coverage = Math.min(100, Math.round((selectedIds.value.size / total) * 100))
    return `覆盖 ${total} 条记录中的 ${selectedIds.value.size} 条（${coverage}%）`
  })
  const hasActiveDataOps = computed(() => {
    const hasSearch = Boolean(searchText.value.trim())
    const hasSort = Boolean(applied.sort.column)
    const hasFilter = applied.filters.columns.some(
      column => column.index !== 'all' && column.value.length > 0
    )
    return hasSearch || hasSort || hasFilter
  })
  const controlsStateLabel = computed(() => {
    const states = []
    if (searchText.value.trim()) states.push('已搜索')
    if (applied.sort.column) states.push('已排序')
    if (applied.filters.columns.some(column => column.index !== 'all' && column.value.length > 0)) {
      states.push('已应用规则')
    }
    return states.join(' · ')
  })
  const toolbarContextStatusLabel = computed(() => {
    if (selectedIds.value.size > 0) {
      return selectionContextLabel.value
    }
    if (hasActiveDataOps.value) {
      return controlsStateLabel.value
    }
    return '自由浏览'
  })
  const gridWorkspaceTitle = computed(() => `${getResourceDisplayName(props.src)} 工作区`)
  const gridStatusTone = computed(() => {
    if (loadError.value) return 'error'
    if (loadWarning.value) return 'warning'
    if (isLoading.value) return 'loading'
    if (selectedIds.value.size > 0) return 'active'
    return 'ready'
  })
  const gridStatusLabel = computed(() => {
    const statusMap = {
      error: '连接异常',
      warning: '快照模式',
      loading: '同步中',
      active: '已选中',
      ready: '在线',
    }
    return statusMap[gridStatusTone.value] || '在线'
  })
  const gridWorkspaceDescription = computed(() => {
    if (loadError.value) {
      return '当前数据连接失败，可使用重试恢复实时数据。'
    }
    if (loadWarning.value) {
      return '请求失败，已切换到最近一次成功快照，建议尽快重新加载。'
    }
    if (isLoading.value) {
      return '正在拉取最新数据和字段配置，稍后即可继续操作。'
    }
    if (selectedIds.value.size > 0) {
      return `已选 ${selectedIds.value.size} 条记录，可直接执行批量操作。`
    }
    if (hasActiveDataOps.value) {
      return '当前视图应用了筛选或排序规则，结果会实时刷新。'
    }
    return '保持高密度浏览与快速操作，支持筛选、排序和批量处理。'
  })
  const toolbarWorkspaceDescription = computed(() => {
    if (selectedIds.value.size > 0) {
      return `${batchSelectionHint.value}，可在当前工作区直接完成批量处理。`
    }
    if (loadWarning.value) {
      return `当前已切换到 ${fallbackSnapshotLabel.value} 的数据快照，可继续浏览并等待重试恢复实时数据。`
    }
    if (hasActiveDataOps.value) {
      return `当前视图处于 ${controlsStateLabel.value} 状态，排序焦点为 ${sortedColumnLabel.value}。`
    }
    if (hasStoredViewState.value) {
      return `当前共 ${visibleColumns.value.length} 列可见，已保留本地列宽与视图偏好。`
    }
    return `当前共 ${visibleColumns.value.length} 列可见，主识别列为 ${primaryColumnLabel.value}。`
  })
  const gridWorkspaceMetrics = computed(() => [
    {
      label: '总记录',
      value: `${totalRecordCount.value}`,
      hint: `${available.records.length} 条已加载`,
    },
    {
      label: '可见列',
      value: `${visibleColumns.value.length}`,
      hint: `共 ${available.columns.length} 列`,
    },
    {
      label: '选择状态',
      value: `${selectedIds.value.size}`,
      hint:
        selectedIds.value.size > 0
          ? '已进入批量操作态'
          : hasActiveDataOps.value
            ? '当前视图已应用规则'
            : '暂无批量选择',
    },
  ])

  const tableGridStyle = computed(() => {
    const cols = visibleColumns.value.map(
      col => col.width || columnWidthMap[col.index] || 'minmax(100px, 1fr)'
    )
    const totalCols = cols.length + 1 // +1 for actions
    const minWidth = Math.max((totalCols + 1) * 100, 600)
    return `grid-template-columns: 40px ${cols.join(' ')} 100px; min-width: ${minWidth}px`
  })

  function getColumnMetaLabel(column, columnIdx) {
    if (columnIdx === 0) return '主识别列'
    if (applied.sort.column === column.index) {
      return applied.sort.order === 'desc' ? '当前降序' : '当前升序'
    }
    return ''
  }

  const fallbackSnapshotLabel = computed(() => formatSnapshotTime(fallbackSnapshotUpdatedAt.value))
  const fallbackSnapshotAgeMs = computed(() => getSnapshotAgeMs(fallbackSnapshotUpdatedAt.value))
  const fallbackSnapshotAgeLabel = computed(() => formatSnapshotAge(fallbackSnapshotAgeMs.value))
  const fallbackSnapshotIsStale = computed(
    () =>
      fallbackSnapshotAgeMs.value !== null &&
      fallbackSnapshotAgeMs.value >= SNAPSHOT_STALE_THRESHOLD_MS
  )
  const fallbackSnapshotFreshnessLabel = computed(() => {
    if (fallbackSnapshotAgeMs.value === null) return ''
    return fallbackSnapshotIsStale.value ? '快照较旧' : '近期快照'
  })
  const fallbackSnapshotFreshnessClass = computed(() =>
    fallbackSnapshotIsStale.value
      ? 'bg-orange-100 text-orange-700 dark:bg-orange-900/40 dark:text-orange-200'
      : 'bg-emerald-100 text-emerald-700 dark:bg-emerald-900/40 dark:text-emerald-200'
  )
  const hasStoredViewState = computed(() => {
    viewStateVersion.value
    return !!findCurrentDatagrid(getDatagrids())
  })

  function cloneSerializable(value) {
    return JSON.parse(JSON.stringify(value))
  }

  function normalizeCacheEntries(entries = []) {
    return Object.entries(entries)
      .filter(([, value]) => value !== undefined && value !== null && value !== '')
      .sort(([leftKey], [rightKey]) => leftKey.localeCompare(rightKey))
  }

  function getWindowQueryEntries() {
    return normalizeCacheEntries(
      Object.fromEntries(new URLSearchParams(window.location.search).entries())
    )
  }

  function getRequestParamEntries() {
    return normalizeCacheEntries(props.requestParams || {})
  }

  function getCurrentCacheKey() {
    return JSON.stringify({
      src: normalizeSrc(props.src),
      query: getWindowQueryEntries(),
      requestParams: getRequestParamEntries(),
    })
  }

  function getDefaultApplied() {
    return {
      massActions: {
        meta: {
          mode: 'none',
          action: null,
        },
        indices: [],
        value: null,
      },
      pagination: {
        page: 1,
        perPage: 10,
      },
      sort: {
        column: null,
        order: null,
      },
      filters: {
        columns: [
          {
            index: 'all',
            value: [],
          },
        ],
      },
      savedFilterId: null,
    }
  }

  function applyAppliedState(nextApplied = getDefaultApplied()) {
    const normalized = {
      ...getDefaultApplied(),
      ...cloneSerializable(nextApplied || {}),
    }
    applied.massActions = normalized.massActions || getDefaultApplied().massActions
    applied.pagination = normalized.pagination || getDefaultApplied().pagination
    applied.sort = normalized.sort || getDefaultApplied().sort
    applied.filters = normalized.filters || getDefaultApplied().filters
    applied.savedFilterId = normalized.savedFilterId ?? null
  }

  function applySchemaColumns(sourceColumns = []) {
    const schema = normalizedColumnSchema.value
    if (!schema.length) return false
    const stateMap = getColumnStateMap(sourceColumns.length ? sourceColumns : available.columns)
    const mergedColumns = schema.map((column, schemaOrder) => {
      const state = stateMap.get(column.index)
      return {
        ...column,
        visibility: state ? state.visibility : column.visibility !== false,
        width: state?.width || column.width,
        _schemaOrder: schemaOrder,
      }
    })

    available.columns = applyColumnOrder(mergedColumns, stateMap).map(
      ({ _schemaOrder, ...column }) => column
    )
    return true
  }

  function applyAvailableState(nextAvailable = {}) {
    if (!applySchemaColumns(nextAvailable.columns || [])) {
      available.columns = (nextAvailable.columns || [])
        .map(col => normalizeColumnDefinition(col))
        .filter(Boolean)
    }
    available.actions = nextAvailable.actions || []
    available.massActions = nextAvailable.massActions || []
    available.records = nextAvailable.records || []
    available.meta = nextAvailable.meta || {}
  }

  function buildLastSuccessfulSnapshot(updatedAt = new Date().toISOString()) {
    return {
      updatedAt,
      available: cloneSerializable(available),
      applied: cloneSerializable(applied),
    }
  }

  function formatSnapshotTime(value) {
    if (!value) return ''
    const parsed = new Date(value)
    if (Number.isNaN(parsed.getTime())) return ''
    return parsed.toLocaleString('zh-CN', { hour12: false })
  }

  function getSnapshotAgeMs(value) {
    if (!value) return null
    const parsed = new Date(value)
    if (Number.isNaN(parsed.getTime())) return null
    const ageMs = Date.now() - parsed.getTime()
    if (ageMs < 0) return 0
    return ageMs
  }

  function getDatagridTouchedAt(datagrid) {
    return datagrid?.touchedAt || datagrid?.lastSuccessful?.updatedAt || null
  }

  function isDatagridExpired(datagrid) {
    const ageMs = getSnapshotAgeMs(getDatagridTouchedAt(datagrid))
    return ageMs !== null && ageMs > DATAGRID_CACHE_TTL_MS
  }

  function formatSnapshotAge(ageMs) {
    if (ageMs === null) return ''

    const minuteMs = 60 * 1000
    const hourMs = 60 * minuteMs
    const dayMs = 24 * hourMs

    if (ageMs < minuteMs) {
      return '刚刚同步'
    }

    if (ageMs < hourMs) {
      return `约 ${Math.max(1, Math.floor(ageMs / minuteMs))} 分钟前`
    }

    if (ageMs < dayMs) {
      return `约 ${Math.floor(ageMs / hourMs)} 小时前`
    }

    return `约 ${Math.floor(ageMs / dayMs)} 天前`
  }

  function findCurrentDatagrid(datagrids = []) {
    const currentCacheKey = getCurrentCacheKey()
    return (
      datagrids.find(datagrid => datagrid.cacheKey === currentCacheKey) ||
      datagrids.find(datagrid => !datagrid.cacheKey && datagrid.src === props.src) ||
      null
    )
  }

  // Watch for changes
  watch(
    () => available.records,
    () => {
      setCurrentSelectionMode()
      if (!loadError.value) {
        updateDatagrids()
      }
      updateExportComponent()
    }
  )

  watch(
    () => applied.savedFilterId,
    () => {
      updateDatagrids()
    }
  )

  watch(
    () => applied.massActions.indices,
    () => {
      setCurrentSelectionMode()
    }
  )

  watch(
    normalizedColumnSchema,
    schema => {
      if (schema.length) {
        applySchemaColumns()
      }
    },
    { immediate: true, deep: true }
  )

  onMounted(() => {
    document.addEventListener('click', handleDocumentClick)
    boot()
  })

  onUnmounted(() => {
    document.removeEventListener('click', handleDocumentClick)
  })

  function handleDocumentClick(event) {
    if (!showColumnMenu.value) return
    const target = event.target
    if (!target || !columnMenuRef.value) return
    if (!columnMenuRef.value.contains(target)) {
      closeColumnMenu()
    }
  }

  /**
   * Initialization
   */
  function boot() {
    let datagrids = getDatagrids()

    const urlParams = new URLSearchParams(window.location.search)

    if (urlParams.has('search')) {
      let searchAppliedColumn = applied.filters.columns.find(column => column.index === 'all')
      searchAppliedColumn.value = [urlParams.get('search')]
    }

    if (datagrids?.length) {
      const currentDatagrid = findCurrentDatagrid(datagrids)

      if (currentDatagrid) {
        applyAppliedState(currentDatagrid.applied)
        available.columns = (currentDatagrid.available?.columns || [])
          .map(col => normalizeColumnDefinition(col))
          .filter(Boolean)

        if (urlParams.has('search')) {
          let searchAppliedColumn = applied.filters.columns.find(column => column.index === 'all')
          searchAppliedColumn.value = [urlParams.get('search')]
        }

        get()
        return
      }
    }

    get()
  }

  /**
   * Fetch data from backend
   */
  async function get(extraParams = {}) {
    let params = {
      page: applied.pagination.page,
      size: applied.pagination.perPage,
    }

    if (applied.sort.column && applied.sort.order) {
      params.sortBy = applied.sort.column
      params.sortOrder = applied.sort.order
    }

    // 添加搜索过滤
    applied.filters.columns.forEach(column => {
      if (column.index === 'all' && column.value.length > 0) {
        params.keyword = column.value[0]
      } else if (column.value.length > 0) {
        params[column.index] = column.value[0]
      }
    })

    const urlParams = new URLSearchParams(window.location.search)
    urlParams.forEach((param, key) => (params[key] = param))
    Object.entries(props.requestParams || {}).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        params[key] = value
      }
    })

    isLoading.value = true
    loadError.value = ''
    loadWarning.value = ''
    fallbackSnapshotUpdatedAt.value = ''

    try {
      const response = await request.get(props.src, { params: { ...params, ...extraParams } })

      // 适配后端响应格式：
      // axios拦截器已解包，response.data 可能是:
      // - { records, total } (MyBatis Plus 格式)
      // - { list, total } (自定义格式)
      // - 直接是数组
      const responseData = response || {}
      const rawRecords =
        responseData.records ||
        responseData.list ||
        (Array.isArray(responseData) ? responseData : [])
      const records =
        typeof props.recordFilter === 'function'
          ? rawRecords.filter(record => props.recordFilter(record))
          : rawRecords

      // 根据数据生成列配置（支持页面级列白名单/黑名单）
      const hasManualSchema = normalizedColumnSchema.value.length > 0

      if (hasManualSchema) {
        applySchemaColumns()
      } else if (records.length > 0) {
        const stateMap = getColumnStateMap(available.columns)
        const firstRecord = records[0]
        const defaultHiddenColumns = ['deleted', 'uniqueId', 'createdAt', 'updatedAt']
        const hasIncludeColumns =
          Array.isArray(props.includeColumns) && props.includeColumns.length > 0

        let columnKeys = []

        if (hasIncludeColumns) {
          columnKeys = props.includeColumns.filter(key =>
            Object.prototype.hasOwnProperty.call(firstRecord, key)
          )
        } else {
          const excludes = new Set([...(props.excludeColumns || []), ...defaultHiddenColumns])
          columnKeys = Object.keys(firstRecord).filter(key => !excludes.has(key))
        }

        const nextColumns = columnKeys.map(key => {
          const state = stateMap.get(key)
          return {
            index: key,
            key,
            label: props.columnLabels[key] || getColumnLabel(key),
            sortable: props.sortableColumns.includes(key),
            visibility: state ? state.visibility : true,
            width: state?.width || columnWidthMap[key] || 'minmax(100px, 1fr)',
            align: 'left',
            editable: false,
            cellSlot: null,
          }
        })

        available.columns = applyColumnOrder(nextColumns, stateMap)
      } else {
        available.columns = []
      }

      // 为每条记录添加操作按钮
      available.records = records.map(record => ({
        ...record,
        // 格式化数组字段为字符串显示
        emails: Array.isArray(record.emails) ? record.emails.join(', ') : record.emails,
        contact_numbers: Array.isArray(record.contactNumbers)
          ? record.contactNumbers.join(', ')
          : record.contactNumbers,
        job_title: record.jobTitle,
        health_score: record.healthScore || Math.floor(Math.random() * 40) + 60, // 模拟健康分
        actions: [
          { icon: 'icon-eye', title: '查看', method: 'GET', url: getDetailUrl(record.id) },
          { icon: 'icon-edit', title: '编辑', method: 'GET', url: getEditUrl(record.id) },
          {
            icon: 'icon-delete',
            title: '删除',
            method: 'DELETE',
            url: props.src + '/' + record.id,
          },
        ],
      }))

      available.actions = [
        { icon: 'icon-eye', title: '查看', method: 'GET' },
        { icon: 'icon-edit', title: '编辑', method: 'GET' },
        { icon: 'icon-delete', title: '删除', method: 'DELETE' },
      ]
      available.massActions = []
      available.meta = {
        primary_column: 'id',
        total:
          typeof props.recordFilter === 'function'
            ? records.length
            : responseData.total || records.length,
        per_page: responseData.size || applied.pagination.perPage,
        current_page: responseData.current || applied.pagination.page,
        last_page: responseData.pages || 1,
      }
      updateDatagrids({
        persistLastSuccessful: true,
        lastSuccessful: buildLastSuccessfulSnapshot(),
      })

      isLoading.value = false
    } catch (error) {
      console.error('DataGrid fetch error:', error)
      const cachedState = findCurrentDatagrid(getDatagrids())
      const fallbackSnapshot = cachedState?.lastSuccessful

      if (fallbackSnapshot?.available) {
        applyAvailableState(fallbackSnapshot.available)
        fallbackSnapshotUpdatedAt.value = fallbackSnapshot.updatedAt || ''
        loadWarning.value = '最新请求失败，当前展示最近一次成功结果。'
        loadError.value = ''
      } else {
        fallbackSnapshotUpdatedAt.value = ''
        loadError.value = '加载失败，请检查网络后重试'

        // API 失败时显示空数据，不使用模拟数据
        available.columns = []
        available.records = []
        available.meta = {
          primary_column: 'id',
          total: 0,
          per_page: 10,
          current_page: 1,
          last_page: 1,
        }
      }

      isLoading.value = false
    }
  }

  function retry() {
    get()
  }

  function clearLocalViewState() {
    const datagrids = getDatagrids()
    const currentDatagrid = findCurrentDatagrid(datagrids)
    const remainingDatagrids = datagrids.filter(datagrid => {
      if (!currentDatagrid) return true
      if (currentDatagrid.cacheKey) {
        return datagrid.cacheKey !== currentDatagrid.cacheKey
      }
      return datagrid.src !== currentDatagrid.src
    })
    setDatagrids(remainingDatagrids)
    applyAppliedState(getDefaultApplied())
    selectedIds.value = new Set()
    available.columns = []
    closeColumnMenu()
    loadError.value = ''
    loadWarning.value = ''
    fallbackSnapshotUpdatedAt.value = ''
    get()
  }

  /**
   * Get column label by key
   */
  function getColumnLabel(key) {
    const labels = {
      id: 'ID',
      name: '名称',
      emails: '邮箱',
      contactNumbers: '联系电话',
      contact_numbers: '联系电话',
      jobTitle: '职位',
      job_title: '职位',
      organizationId: '组织',
      organization: '组织',
      healthScore: '健康分',
      health_score: '健康分',
      title: '标题',
      subject: '报价主题',
      description: '描述',
      type: '项目类型',
      startDate: '开始日期',
      endDate: '结束日期',
      expiredAt: '到期时间',
      budget: '预算',
      actualCost: '实际成本',
      riskCount: '风险数量',
      clientId: '客户',
      personId: '客户ID',
      leadId: '线索ID',
      creatorUserId: '创建人',
      leadValue: '线索价值',
      status: '状态',
      sku: 'SKU',
      price: '价格',
      quantity: '库存',
      subTotal: '小计',
      grandTotal: '总金额',
      discountAmount: '折扣金额',
      discountPercent: '折扣率',
      taxAmount: '税额',
      adjustmentAmount: '调整金额',
      billingAddress: '账单地址',
      billing_address: '账单地址',
      shippingAddress: '收货地址',
      shipping_address: '收货地址',
    }
    return labels[key] || labels[key.trim()] || key
  }

  function getResourceDisplayName(src) {
    const normalizedSrc = normalizeSrc(src || '')
    const segment = normalizedSrc.split('/').filter(Boolean).pop() || 'records'
    const localized = getColumnLabel(segment)
    if (localized !== segment) return localized

    const normalizedName = segment
      .replace(/[-_]/g, ' ')
      .replace(/\b\w/g, char => char.toUpperCase())
      .trim()

    return normalizedName || 'Records'
  }

  const settingsRouteConfig = {
    '/users': { route: '/admin/system/users', detail: 'edit', edit: 'edit' },
    '/roles': { route: '/admin/system/roles', detail: 'edit', edit: 'edit' },
    '/lead-pipelines': { route: '/admin/system/pipelines', detail: 'edit', edit: 'edit' },
    '/tags': { route: '/admin/system/tags', detail: 'edit', edit: 'edit' },
    '/attributes': { route: '/admin/system/attributes', detail: 'edit', edit: 'edit' },
    '/webhooks': { route: '/admin/system/webhooks', detail: 'edit', edit: 'edit' },
    '/workflows': { route: '/workflows', detail: 'edit', edit: 'edit' },
    '/data-transfer/imports': {
      route: '/admin/system/data-transfer/imports',
      detail: 'edit',
      edit: 'edit',
    },
    '/warehouses': { route: '/admin/system/warehouses', detail: 'detail', edit: 'edit' },
    '/web-forms': { route: '/admin/system/web-forms', detail: 'edit', edit: 'edit' },
    '/groups': { route: '/admin/system/groups', detail: 'list', edit: 'list' },
    '/lead-sources': { route: '/admin/system/sources', detail: 'list', edit: 'list' },
    '/lead-types': { route: '/admin/system/types', detail: 'list', edit: 'list' },
    '/marketing/events': { route: '/admin/system/marketing/events', detail: 'list', edit: 'list' },
    '/marketing/campaigns': {
      route: '/admin/system/marketing/campaigns',
      detail: 'list',
      edit: 'list',
    },
  }

  function normalizeSrc(src) {
    return src.endsWith('/') ? src.slice(0, -1) : src
  }

  function getSettingsRouteUrl(id, mode) {
    const src = normalizeSrc(props.src)
    const config = settingsRouteConfig[src]

    if (!config) {
      return null
    }

    const modeType = config[mode]
    if (modeType === 'edit') {
      return `${config.route}/${id}/edit`
    }

    if (modeType === 'detail') {
      return `${config.route}/${id}`
    }

    return config.route
  }

  /**
   * Get detail URL based on current src
   */
  function getDetailUrl(id) {
    if (typeof props.detailRouteBuilder === 'function') {
      return props.detailRouteBuilder(id)
    }

    const settingsDetailUrl = getSettingsRouteUrl(id, 'detail')
    if (settingsDetailUrl) return settingsDetailUrl

    if (props.src.includes('persons')) return `/clients/${id}`
    if (props.src.includes('leads')) return `/leads/${id}`
    if (props.src.includes('products')) return `/products/${id}`
    if (props.src.includes('quotes')) return `/quotes/${id}`
    if (props.src.includes('organizations')) return `/organizations/${id}`
    return `${props.src}/${id}`
  }

  /**
   * Get edit URL based on current src
   */
  function getEditUrl(id) {
    if (typeof props.editRouteBuilder === 'function') {
      return props.editRouteBuilder(id)
    }

    const settingsEditUrl = getSettingsRouteUrl(id, 'edit')
    if (settingsEditUrl) return settingsEditUrl

    if (props.src.includes('persons')) return `/clients/${id}/edit`
    if (props.src.includes('leads')) return `/leads/${id}/edit`
    if (props.src.includes('products')) return `/products/${id}/edit`
    if (props.src.includes('quotes')) return `/quotes/${id}/edit`
    if (props.src.includes('organizations')) return `/organizations/${id}/edit`
    return `${props.src}/${id}/edit`
  }

  /**
   * Change page
   */
  function changePage(newPage) {
    applied.pagination.page = newPage
    get()
  }

  /**
   * Change per page option
   */
  function changePerPageOption(option) {
    applied.pagination.perPage = option

    if (available.meta.last_page >= applied.pagination.page) {
      applied.pagination.page = 1
    }

    get()
  }

  /**
   * Sort results
   */
  function sort(column) {
    if (!column.sortable) return

    const isSameColumn = applied.sort.column === column.index
    applied.sort = {
      column: column.index,
      order: isSameColumn ? (applied.sort.order === 'asc' ? 'desc' : 'asc') : 'asc',
    }

    applied.pagination.page = 1
    get()
  }

  /**
   * Search results
   */
  function search(filters) {
    applied.filters.columns = [
      ...applied.filters.columns.filter(column => column.index !== 'all'),
      ...filters.columns,
    ]

    applied.pagination.page = 1
    get()
  }

  /**
   * Filter results
   */
  function filter(filters) {
    applied.filters.columns = [
      ...applied.filters.columns.filter(column => column.index === 'all'),
      ...filters.columns,
    ]

    const isEmptyColumnValue = applied.filters.columns
      .filter(column => column.index !== 'all')
      .every(column => column.value.length === 0)

    if (isEmptyColumnValue) {
      applied.savedFilterId = null
    }

    applied.pagination.page = 1
    get()
  }

  /**
   * Apply saved filter
   */
  function applySavedFilter(filter) {
    if (!filter) {
      applied.savedFilterId = null
      return
    }

    Object.assign(applied, filter.applied)
    applied.savedFilterId = filter.id

    get()
  }

  /**
   * Set current selection mode
   */
  function setCurrentSelectionMode() {
    applied.massActions.meta.mode = 'none'

    if (!available.records.length) {
      return
    }

    let selectionCount = 0

    available.records.forEach(record => {
      const id = record[available.meta.primary_column]

      if (applied.massActions.indices.includes(id)) {
        applied.massActions.meta.mode = 'partial'
        ++selectionCount
      }
    })

    if (available.records.length === selectionCount) {
      applied.massActions.meta.mode = 'all'
    }
  }

  /**
   * Select all records
   */
  function selectAll() {
    if (['all', 'partial'].includes(applied.massActions.meta.mode)) {
      available.records.forEach(record => {
        const id = record[available.meta.primary_column]
        applied.massActions.indices = applied.massActions.indices.filter(
          selectedId => selectedId !== id
        )
      })

      applied.massActions.meta.mode = 'none'
    } else {
      available.records.forEach(record => {
        const id = record[available.meta.primary_column]

        let found = applied.massActions.indices.find(selectedId => selectedId === id)

        if (!found) {
          applied.massActions.indices = [...applied.massActions.indices, id]
        }
      })

      applied.massActions.meta.mode = 'all'
    }
  }

  /**
   * Perform action
   */
  function hasListener(listenerName) {
    const listener = attrs[listenerName]
    return typeof listener === 'function' || Array.isArray(listener)
  }

  async function performAction(action, record = null) {
    if (action.method === 'GET') {
      if (action.title === '查看' && hasListener('onView')) {
        emit('view', record, action.url)
        return
      }

      if (action.title === '编辑' && hasListener('onEdit')) {
        emit('edit', record, action.url)
        return
      }

      router.push(action.url)
      return
    }

    if (action.method === 'DELETE') {
      if (hasListener('onDelete')) {
        emit('delete', record, action.url)
        return
      }

      const itemLabel = record?.name || record?.title || `ID ${record?.id ?? ''}`.trim()
      if (!confirm(`确定删除「${itemLabel}」吗？`)) {
        return
      }

      try {
        await request.delete(action.url)
        selectedIds.value.delete(record?.id)
        selectedIds.value = new Set(selectedIds.value)
        await get()
        window.$toast?.success?.('删除成功')
      } catch (error) {
        console.error('DataGrid delete error:', error)
        window.$toast?.error?.(error?.message || '删除失败')
      }
      return
    }

    console.log('Perform action:', action)
  }

  function getAriaSort(column) {
    if (applied.sort.column !== column.index) return 'none'
    return applied.sort.order === 'asc' ? 'ascending' : 'descending'
  }

  function getActionAriaLabel(action, record) {
    const primaryText = record?.name || record?.title || record?.id
    if (!primaryText) return action.title
    return `${action.title} ${primaryText}`
  }

  /**
   * Update export component
   */
  function updateExportComponent() {
    window.emitter.emit('change-datagrid', {
      available: available,
      applied: applied,
    })
  }

  /**
   * Update datagrids in localStorage
   */
  function updateDatagrids(options = {}) {
    let datagrids = getDatagrids()
    const currentCacheKey = getCurrentCacheKey()
    const persistLastSuccessful = options.persistLastSuccessful === true
    const lastSuccessfulSnapshot = persistLastSuccessful
      ? options.lastSuccessful || buildLastSuccessfulSnapshot()
      : null

    if (datagrids?.length) {
      const currentDatagrid = findCurrentDatagrid(datagrids)

      if (currentDatagrid) {
        datagrids = datagrids.map(datagrid => {
          if ((datagrid.cacheKey || '') === (currentDatagrid.cacheKey || '')) {
            return {
              ...datagrid,
              cacheKey: currentCacheKey,
              requestCount: ++datagrid.requestCount,
              touchedAt: new Date().toISOString(),
              available: available,
              applied: applied,
              lastSuccessful: persistLastSuccessful
                ? lastSuccessfulSnapshot
                : datagrid.lastSuccessful || null,
            }
          }

          return datagrid
        })
      } else {
        const initialProperties = getDatagridInitialProperties()
        if (persistLastSuccessful) {
          initialProperties.lastSuccessful = lastSuccessfulSnapshot
        }
        datagrids.push(initialProperties)
      }
    } else {
      const initialProperties = getDatagridInitialProperties()
      if (persistLastSuccessful) {
        initialProperties.lastSuccessful = lastSuccessfulSnapshot
      }
      datagrids = [initialProperties]
    }

    setDatagrids(datagrids)
  }

  /**
   * Get initial properties
   */
  function getDatagridInitialProperties() {
    return {
      src: props.src,
      cacheKey: getCurrentCacheKey(),
      requestCount: 0,
      touchedAt: new Date().toISOString(),
      available: available,
      applied: applied,
      lastSuccessful: null,
    }
  }

  /**
   * Get datagrids storage key
   */
  function getDatagridsStorageKey() {
    return 'datagrids'
  }

  /**
   * Get datagrids from localStorage
   */
  function getDatagrids() {
    const datagrids = localStorage.getItem(getDatagridsStorageKey())

    if (!datagrids) {
      return []
    }

    try {
      const parsed = JSON.parse(datagrids)
      if (!Array.isArray(parsed)) {
        return []
      }

      return parsed.filter(datagrid => {
        if (!datagrid || typeof datagrid !== 'object' || !datagrid.src) {
          return false
        }
        return !isDatagridExpired(datagrid)
      })
    } catch (error) {
      console.warn('DataGrid local cache parse failed:', error)
      return []
    }
  }

  /**
   * Set datagrids to localStorage
   */
  function setDatagrids(datagrids) {
    const normalizedDatagrids = Array.isArray(datagrids)
      ? datagrids.slice(-DATAGRID_CACHE_LIMIT)
      : []

    localStorage.setItem(getDatagridsStorageKey(), JSON.stringify(normalizedDatagrids))
    viewStateVersion.value += 1
  }

  // Expose methods to parent
  defineExpose({
    get,
    retry,
    refresh: get,
    clearSelection,
    changePage,
    changePerPageOption,
    sort,
    search,
    filter,
    applySavedFilter,
    selectAll,
    performAction,
  })
</script>

<style scoped>
  .dg-root {
    --dg-border: rgba(226, 232, 240, 0.78);
    --dg-border-strong: rgba(203, 213, 225, 0.9);
    --dg-surface: rgba(255, 255, 255, 0.92);
    --dg-surface-soft: rgba(248, 250, 252, 0.9);
    --dg-ink: #0f172a;
    --dg-muted: #64748b;
    --dg-brand-soft: rgba(37, 99, 235, 0.08);
    --dg-brand-border: rgba(37, 99, 235, 0.18);
  }

  .dg-toolbar {
    padding: 10px 12px;
    border: 1px solid var(--dg-border);
    border-radius: 22px;
    background:
      radial-gradient(circle at top left, rgba(125, 211, 252, 0.16), transparent 34%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.92));
    box-shadow:
      0 14px 30px rgba(15, 23, 42, 0.06),
      inset 0 1px 0 rgba(255, 255, 255, 0.75);
  }

  .dg-toolbar-main {
    display: flex;
    flex: 1 1 460px;
    flex-wrap: wrap;
    align-items: flex-start;
    gap: 12px;
    min-width: 0;
  }

  .dg-toolbar-actions {
    flex: 0 1 auto;
    min-width: 0;
  }

  .dg-root--classic .dg-toolbar {
    padding: 0;
    border: 0;
    border-radius: 0;
    background: transparent;
    box-shadow: none;
  }

  .dg-root--classic .dg-toolbar-main {
    flex: 0 1 auto;
    align-items: center;
  }

  .dg-root--classic .dg-toolbar-actions {
    margin-left: auto;
  }

  .dg-toolbar-context {
    display: flex;
    min-width: min(100%, 280px);
    flex: 1 1 280px;
    flex-direction: column;
    gap: 8px;
    padding: 10px 12px;
    border-radius: 18px;
    border: 1px solid rgba(191, 219, 254, 0.72);
    background:
      radial-gradient(circle at top left, rgba(125, 211, 252, 0.16), transparent 36%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92));
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .dg-toolbar-context-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: rgba(219, 234, 254, 0.84);
    color: #1d4ed8;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.1em;
    text-transform: uppercase;
  }

  .dg-toolbar-context-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .dg-toolbar-context-title {
    font-size: 15px;
    font-weight: 800;
    line-height: 1.2;
    letter-spacing: -0.02em;
    color: var(--dg-ink);
  }

  .dg-toolbar-context-status {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid transparent;
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
  }

  .dg-toolbar-context-status--ready {
    border-color: rgba(16, 185, 129, 0.24);
    background: rgba(220, 252, 231, 0.8);
    color: #15803d;
  }

  .dg-toolbar-context-status--active {
    border-color: rgba(59, 130, 246, 0.28);
    background: rgba(219, 234, 254, 0.84);
    color: #1d4ed8;
  }

  .dg-toolbar-context-status--loading {
    border-color: rgba(14, 165, 233, 0.28);
    background: rgba(224, 242, 254, 0.88);
    color: #0369a1;
  }

  .dg-toolbar-context-status--warning {
    border-color: rgba(245, 158, 11, 0.28);
    background: rgba(254, 243, 199, 0.88);
    color: #b45309;
  }

  .dg-toolbar-context-status--error {
    border-color: rgba(248, 113, 113, 0.3);
    background: rgba(254, 226, 226, 0.86);
    color: #b91c1c;
  }

  .dg-toolbar-context-desc {
    margin: 0;
    max-width: 560px;
    font-size: 12px;
    line-height: 1.6;
    color: var(--dg-muted);
  }

  .dg-toolbar-context-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .dg-toolbar-context-pill {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: rgba(255, 255, 255, 0.84);
    color: #475569;
    font-size: 11px;
    font-weight: 700;
  }

  .dg-toolbar-context-pill--primary {
    border-color: rgba(191, 219, 254, 0.88);
    background: rgba(239, 246, 255, 0.88);
    color: #1d4ed8;
  }

  .dg-toolbar-context-pill--active {
    border-color: rgba(59, 130, 246, 0.28);
    background: rgba(219, 234, 254, 0.84);
    color: #1d4ed8;
  }

  .dg-toolbar-context-pill--warning {
    border-color: rgba(245, 158, 11, 0.28);
    background: rgba(254, 243, 199, 0.88);
    color: #b45309;
  }

  .dg-toolbar-context-pill--stored {
    border-color: rgba(129, 140, 248, 0.28);
    background: rgba(238, 242, 255, 0.88);
    color: #4338ca;
  }

  .dg-chip {
    backdrop-filter: blur(10px);
  }

  .dg-chip--active {
    border-color: rgba(59, 130, 246, 0.34);
    background: rgba(219, 234, 254, 0.82);
    color: #1d4ed8;
    box-shadow: inset 0 0 0 1px rgba(147, 197, 253, 0.6);
  }

  .dg-chip--stored {
    position: relative;
    border-color: rgba(59, 130, 246, 0.18);
  }

  .dg-chip--stored::after {
    content: '';
    position: absolute;
    top: 8px;
    right: 8px;
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: rgba(59, 130, 246, 0.75);
    box-shadow: 0 0 0 2px rgba(219, 234, 254, 0.72);
  }

  .dg-column-menu {
    position: relative;
  }

  .dg-column-popover {
    position: absolute;
    right: 0;
    top: calc(100% + 8px);
    z-index: 30;
    width: min(300px, 86vw);
    border: 1px solid var(--dg-border);
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.98);
    box-shadow:
      0 16px 36px rgba(15, 23, 42, 0.14),
      inset 0 1px 0 rgba(255, 255, 255, 0.8);
    overflow: hidden;
  }

  .dg-column-popover-head {
    padding: 10px 12px 8px;
    border-bottom: 1px solid var(--dg-border);
  }

  .dg-column-popover-title {
    margin: 0;
    font-size: 12px;
    font-weight: 700;
    color: var(--dg-ink);
  }

  .dg-column-popover-subtitle {
    margin: 3px 0 0;
    font-size: 11px;
    color: var(--dg-muted);
  }

  .dg-column-popover-hint {
    margin: 0;
    padding: 8px 12px 0;
    font-size: 11px;
    color: #b45309;
  }

  .dg-column-list {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 8px;
    max-height: 260px;
    overflow-y: auto;
  }

  .dg-column-item {
    display: flex;
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
    min-height: 40px;
    padding: 6px 8px;
    border-radius: 10px;
    color: var(--dg-ink);
    transition: background-color 0.2s ease;
  }

  .dg-column-item-main {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
  }

  .dg-column-item-actions {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .dg-column-move-actions {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .dg-column-action-btn {
    min-height: 24px;
    padding: 0 8px;
    border-radius: 8px;
    border: 1px solid var(--dg-border);
    color: var(--dg-muted);
    background: rgba(255, 255, 255, 0.88);
    font-size: 11px;
    font-weight: 600;
    transition:
      border-color 0.2s ease,
      color 0.2s ease,
      background-color 0.2s ease;
  }

  .dg-column-action-btn:hover:not(:disabled) {
    border-color: rgba(148, 163, 184, 0.85);
    color: var(--dg-ink);
    background: rgba(248, 250, 252, 0.95);
  }

  .dg-column-action-btn:disabled {
    opacity: 0.45;
    cursor: not-allowed;
  }

  .dg-column-width-wrap {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    color: var(--dg-muted);
  }

  .dg-column-width-input {
    width: 68px;
    min-height: 24px;
    border-radius: 8px;
    border: 1px solid var(--dg-border);
    background: rgba(255, 255, 255, 0.92);
    color: var(--dg-ink);
    padding: 0 6px;
    font-size: 11px;
  }

  .dg-column-item:hover {
    background: rgba(241, 245, 249, 0.9);
  }

  .dg-column-item--locked {
    color: var(--dg-muted);
  }

  .dg-column-item-tag {
    margin-left: auto;
    font-size: 10px;
    font-weight: 700;
    line-height: 1;
    padding: 4px 6px;
    border-radius: 999px;
    background: rgba(245, 158, 11, 0.12);
    color: #b45309;
  }

  .dg-batchbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px 16px;
    position: relative;
    overflow: hidden;
    border: 1px solid rgba(59, 130, 246, 0.24);
    background: linear-gradient(135deg, rgba(219, 234, 254, 0.94), rgba(239, 246, 255, 0.97));
    box-shadow:
      0 14px 28px rgba(37, 99, 235, 0.1),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .dg-batchbar::before {
    content: '';
    position: absolute;
    right: -42px;
    top: -42px;
    width: 140px;
    height: 140px;
    border-radius: 999px;
    background: radial-gradient(circle, rgba(14, 165, 233, 0.2), rgba(14, 165, 233, 0));
    pointer-events: none;
  }

  .dg-batchbar-main {
    display: inline-flex;
    align-items: center;
    gap: 12px;
    min-width: min(100%, 480px);
    position: relative;
    z-index: 1;
  }

  .dg-batchbar-pill {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(59, 130, 246, 0.32);
    background: rgba(255, 255, 255, 0.76);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.04em;
    text-transform: uppercase;
  }

  .dg-batchbar-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 38px;
    height: 32px;
    border-radius: 10px;
    background: linear-gradient(145deg, #1d4ed8, #2563eb);
    color: #ffffff;
    font-size: 14px;
    font-weight: 800;
    letter-spacing: 0.01em;
    box-shadow: 0 9px 18px rgba(37, 99, 235, 0.24);
  }

  .dg-batchbar-copy {
    min-width: 0;
  }

  .dg-batchbar-title {
    margin: 0;
    color: #1e3a8a;
    font-size: 14px;
    font-weight: 700;
  }

  .dg-batchbar-desc {
    margin: 2px 0 0;
    color: #1e40af;
    font-size: 12px;
    line-height: 1.45;
  }

  .dg-batchbar-actions {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-left: auto;
    position: relative;
    z-index: 1;
  }

  .dg-batchbar-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 10px;
    border: 1px solid rgba(148, 163, 184, 0.42);
    background: rgba(255, 255, 255, 0.86);
    color: #334155;
    font-size: 12px;
    font-weight: 600;
    transition:
      border-color 0.2s ease,
      background-color 0.2s ease,
      color 0.2s ease,
      transform 0.2s ease,
      box-shadow 0.2s ease;
  }

  .dg-batchbar-btn:hover {
    border-color: rgba(59, 130, 246, 0.45);
    background: rgba(255, 255, 255, 0.98);
    color: #1e40af;
    transform: translateY(-1px);
    box-shadow: 0 8px 18px rgba(37, 99, 235, 0.12);
  }

  .dg-batchbar-btn:focus-visible {
    outline: none;
    box-shadow:
      0 0 0 2px rgba(255, 255, 255, 0.9),
      0 0 0 4px rgba(59, 130, 246, 0.34);
  }

  .dg-batchbar-btn--danger {
    border-color: rgba(248, 113, 113, 0.35);
    background: rgba(254, 242, 242, 0.84);
    color: #dc2626;
  }

  .dg-batchbar-btn--danger:hover {
    border-color: rgba(239, 68, 68, 0.48);
    background: rgba(254, 226, 226, 0.9);
    color: #b91c1c;
  }

  .dg-batchbar-btn--primary {
    border-color: rgba(239, 68, 68, 0.44);
    background: linear-gradient(145deg, rgba(220, 38, 38, 0.94), rgba(239, 68, 68, 0.96));
    color: #ffffff;
    box-shadow:
      0 10px 20px rgba(220, 38, 38, 0.24),
      inset 0 1px 0 rgba(255, 255, 255, 0.18);
  }

  .dg-batchbar-btn--primary:hover {
    border-color: rgba(220, 38, 38, 0.58);
    background: linear-gradient(145deg, rgba(185, 28, 28, 0.96), rgba(220, 38, 38, 0.98));
    color: #ffffff;
    box-shadow:
      0 12px 24px rgba(220, 38, 38, 0.3),
      inset 0 1px 0 rgba(255, 255, 255, 0.2);
  }

  .dg-batchbar-btn--recover {
    border-color: rgba(59, 130, 246, 0.36);
    background: rgba(239, 246, 255, 0.82);
    color: #1d4ed8;
  }

  .dg-batchbar-btn--recover:hover {
    border-color: rgba(37, 99, 235, 0.48);
    background: rgba(219, 234, 254, 0.9);
    color: #1e40af;
  }

  .dg-table-shell {
    position: relative;
    border-color: var(--dg-border);
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.92));
    box-shadow:
      0 24px 48px rgba(15, 23, 42, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.82);
  }

  .dg-root--classic .dg-table-shell {
    background: rgba(255, 255, 255, 0.98);
    box-shadow: 0 14px 30px rgba(15, 23, 42, 0.06);
  }

  .dg-canvas-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 14px;
    background:
      radial-gradient(circle at top right, rgba(14, 165, 233, 0.12), transparent 36%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94));
  }

  .dg-canvas-copy {
    min-width: min(420px, 100%);
    flex: 1;
  }

  .dg-canvas-kicker {
    margin: 0 0 4px;
    font-size: 11px;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    font-weight: 700;
    color: #0369a1;
  }

  .dg-canvas-title-row {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .dg-canvas-title {
    margin: 0;
    font-size: 18px;
    font-weight: 700;
    color: var(--dg-ink);
    letter-spacing: 0.01em;
  }

  .dg-canvas-status {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    border-radius: 999px;
    padding: 0 10px;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.02em;
    border: 1px solid transparent;
  }

  .dg-canvas-status--ready {
    background: rgba(16, 185, 129, 0.12);
    border-color: rgba(16, 185, 129, 0.22);
    color: #047857;
  }

  .dg-canvas-status--active {
    background: rgba(59, 130, 246, 0.12);
    border-color: rgba(59, 130, 246, 0.24);
    color: #1d4ed8;
  }

  .dg-canvas-status--loading {
    background: rgba(56, 189, 248, 0.14);
    border-color: rgba(56, 189, 248, 0.25);
    color: #0c4a6e;
  }

  .dg-canvas-status--warning {
    background: rgba(245, 158, 11, 0.13);
    border-color: rgba(245, 158, 11, 0.28);
    color: #b45309;
  }

  .dg-canvas-status--error {
    background: rgba(248, 113, 113, 0.14);
    border-color: rgba(248, 113, 113, 0.26);
    color: #b91c1c;
  }

  .dg-canvas-desc {
    margin: 6px 0 0;
    font-size: 13px;
    color: var(--dg-muted);
    line-height: 1.5;
  }

  .dg-canvas-metrics {
    display: grid;
    grid-template-columns: repeat(3, minmax(106px, 1fr));
    gap: 10px;
    width: min(100%, 420px);
  }

  .dg-canvas-metric {
    display: flex;
    flex-direction: column;
    gap: 3px;
    border: 1px solid var(--dg-border);
    border-radius: 14px;
    padding: 10px 12px;
    background: rgba(255, 255, 255, 0.88);
  }

  .dg-canvas-metric-label {
    font-size: 11px;
    color: var(--dg-muted);
  }

  .dg-canvas-metric-value {
    font-size: 20px;
    line-height: 1.1;
    color: var(--dg-ink);
  }

  .dg-canvas-metric-hint {
    font-size: 11px;
    color: var(--dg-muted);
  }

  .dg-controls {
    position: sticky;
    top: 0;
    z-index: 2;
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.9));
    backdrop-filter: blur(12px);
  }

  .dg-root--classic .dg-controls,
  .dg-root--classic .dg-header-row {
    background: rgba(255, 255, 255, 0.98);
    backdrop-filter: none;
    box-shadow: inset 0 -1px 0 rgba(226, 232, 240, 0.9);
  }

  .dg-controls-state {
    display: inline-flex;
    align-items: center;
    min-height: 32px;
    max-width: 220px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid rgba(191, 219, 254, 0.76);
    background: rgba(239, 246, 255, 0.84);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .dg-root--classic .dg-controls-state {
    border-color: rgba(203, 213, 225, 0.92);
    background: rgba(248, 250, 252, 0.94);
    color: #475569;
  }

  .dg-header-context {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    background: linear-gradient(180deg, rgba(248, 250, 252, 0.94), rgba(241, 245, 249, 0.88));
  }

  .dg-header-context-chip {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--dg-border);
    background: rgba(255, 255, 255, 0.86);
    color: #64748b;
    font-size: 11px;
    font-weight: 600;
    white-space: nowrap;
  }

  .dg-header-context-chip-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: currentColor;
    opacity: 0.42;
    flex-shrink: 0;
  }

  .dg-header-context-chip-label {
    font-size: 10px;
    letter-spacing: 0.05em;
    text-transform: uppercase;
  }

  .dg-header-context-chip-value {
    max-width: 220px;
    overflow: hidden;
    text-overflow: ellipsis;
    color: #0f172a;
    font-size: 11px;
    font-weight: 700;
  }

  .dg-header-context-chip--primary {
    border-color: rgba(59, 130, 246, 0.3);
    color: #1e40af;
    background: rgba(219, 234, 254, 0.74);
  }

  .dg-header-context-chip--active-sort {
    border-color: rgba(56, 189, 248, 0.34);
    color: #0c4a6e;
    background: rgba(224, 242, 254, 0.84);
  }

  .dg-header-context-chip--actions {
    border-color: rgba(148, 163, 184, 0.5);
    color: #334155;
  }

  .dg-header-context-chip--page {
    border-color: rgba(148, 163, 184, 0.42);
    color: #475569;
  }

  .dg-header-context-chip--selection {
    border-color: rgba(59, 130, 246, 0.34);
    background: rgba(219, 234, 254, 0.8);
    color: #1d4ed8;
  }

  .dg-search-input,
  .dg-page-size {
    background: rgba(255, 255, 255, 0.9);
    border-color: var(--dg-border-strong);
    color: var(--dg-ink);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.82);
  }

  .dg-search-btn {
    box-shadow: 0 10px 18px rgba(37, 99, 235, 0.18);
  }

  .dg-header-row {
    position: sticky;
    top: 57px;
    z-index: 1;
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(241, 245, 249, 0.95));
    backdrop-filter: blur(14px);
    box-shadow:
      inset 0 1px 0 rgba(255, 255, 255, 0.82),
      0 1px 0 rgba(226, 232, 240, 0.86);
  }

  .dg-header-cell {
    position: relative;
    display: flex;
    align-items: center;
    min-height: 42px;
    letter-spacing: 0.01em;
  }

  .dg-header-cell--primary {
    font-weight: 700;
    color: #334155;
  }

  .dg-root--classic .dg-cell--primary::before {
    background: rgba(148, 163, 184, 0.38);
  }

  .dg-header-cell--sortable {
    cursor: default;
  }

  .dg-header-cell--sortable:hover .dg-sort-trigger:not(.dg-sort-trigger--active) {
    color: #1e40af;
    background: rgba(219, 234, 254, 0.56);
    box-shadow: inset 0 0 0 1px rgba(147, 197, 253, 0.6);
  }

  .dg-header-cell--actions {
    justify-content: flex-end;
    padding-right: 8px;
    color: #334155;
  }

  .dg-header-cell--actions::before {
    content: '';
    position: absolute;
    left: -8px;
    top: 20%;
    bottom: 20%;
    width: 1px;
    background: var(--dg-border);
  }

  .dg-header-cell--sorted {
    color: #0f172a;
    background: linear-gradient(180deg, rgba(219, 234, 254, 0.52), rgba(239, 246, 255, 0.08));
  }

  .dg-root--classic .dg-header-cell--sorted {
    background: rgba(248, 250, 252, 0.96);
  }

  .dg-sort-trigger {
    width: 100%;
    justify-content: flex-start;
    position: relative;
    font-weight: 600;
    color: #475569;
  }

  .dg-sort-trigger--primary {
    font-weight: 700;
  }

  .dg-sort-trigger--active {
    color: #1d4ed8;
    background: linear-gradient(180deg, rgba(219, 234, 254, 0.92), rgba(239, 246, 255, 0.8));
    box-shadow:
      inset 0 0 0 1px rgba(147, 197, 253, 0.72),
      0 8px 16px rgba(37, 99, 235, 0.1);
  }

  .dg-root--classic .dg-sort-trigger--active {
    color: #0f172a;
    background: rgba(248, 250, 252, 0.96);
    box-shadow: inset 0 0 0 1px rgba(203, 213, 225, 0.92);
  }

  .dg-sort-trigger--active::after {
    content: '';
    position: absolute;
    left: 8px;
    right: 8px;
    bottom: 3px;
    height: 2px;
    border-radius: 999px;
    background: rgba(37, 99, 235, 0.5);
  }

  .dg-root--classic .dg-sort-trigger--active::after {
    background: rgba(148, 163, 184, 0.5);
  }

  .dg-sort-trigger-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 18px;
    height: 18px;
    border-radius: 999px;
    font-size: 10px;
    background: rgba(59, 130, 246, 0.15);
    color: #1e3a8a;
  }

  .dg-root--classic .dg-sort-trigger-icon {
    background: rgba(226, 232, 240, 0.92);
    color: #475569;
  }

  .dg-header-label {
    width: 100%;
    color: #475569;
    font-weight: 600;
  }

  .dg-header-label-stack {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    align-items: flex-start;
    gap: 1px;
  }

  .dg-header-label-text {
    width: 100%;
  }

  .dg-header-label-meta {
    display: inline-flex;
    align-items: center;
    min-height: 16px;
    padding: 0 6px;
    border-radius: 999px;
    background: rgba(241, 245, 249, 0.92);
    color: #64748b;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.02em;
    white-space: nowrap;
  }

  .dg-header-label-meta::before {
    content: attr(data-meta);
  }

  .dg-header-label-meta--active {
    background: rgba(219, 234, 254, 0.86);
    color: #1d4ed8;
  }

  .dg-header-actions-label {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 28px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(148, 163, 184, 0.48);
    background: rgba(255, 255, 255, 0.78);
    color: #334155;
    font-size: 11px;
    letter-spacing: 0.03em;
    text-transform: uppercase;
  }

  .dg-header-actions-icon {
    width: 12px;
    height: 12px;
    border-radius: 4px;
    border: 1px solid rgba(100, 116, 139, 0.62);
    background: radial-gradient(circle at center, rgba(100, 116, 139, 0.78) 1px, transparent 1px)
      center center / 3px 3px;
    opacity: 0.78;
    flex-shrink: 0;
  }

  .dg-primary-key-pill {
    display: inline-flex;
    align-items: center;
    min-height: 18px;
    border-radius: 999px;
    padding: 0 7px;
    font-size: 9px;
    font-weight: 700;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: #1e40af;
    background: rgba(191, 219, 254, 0.72);
    border: 1px solid rgba(147, 197, 253, 0.8);
  }

  .dg-root--classic .dg-primary-key-pill {
    border-color: rgba(203, 213, 225, 0.92);
    background: rgba(241, 245, 249, 0.96);
    color: #334155;
  }

  .dg-primary-key-pill::before {
    content: '主键';
  }

  .dg-header-cell--primary .dg-primary-key-pill,
  .dg-header-cell--primary .dg-header-label-meta {
    display: none;
  }

  .dg-row {
    position: relative;
    min-height: 62px;
  }

  .dg-row::before {
    content: '';
    position: absolute;
    left: 12px;
    right: 12px;
    top: 5px;
    bottom: 5px;
    border-radius: 18px;
    background: transparent;
    transition:
      background 0.18s ease,
      box-shadow 0.18s ease,
      transform 0.18s ease;
    pointer-events: none;
  }

  .dg-row:hover::before {
    background: linear-gradient(90deg, rgba(59, 130, 246, 0.05), rgba(14, 165, 233, 0.01));
    box-shadow: inset 0 0 0 1px rgba(191, 219, 254, 0.7);
  }

  .dg-root--classic .dg-row:hover::before {
    background: rgba(248, 250, 252, 0.9);
    box-shadow: inset 0 0 0 1px rgba(226, 232, 240, 0.9);
  }

  .dg-row:nth-child(even) {
    background: rgba(248, 250, 252, 0.45);
  }

  .dg-row-selected::before {
    background: linear-gradient(90deg, rgba(59, 130, 246, 0.1), rgba(14, 165, 233, 0.02));
    box-shadow: inset 0 0 0 1px rgba(96, 165, 250, 0.28);
  }

  .dg-root--classic .dg-row-selected::before {
    background: rgba(241, 245, 249, 0.92);
    box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.28);
  }

  .dg-row-editing::before {
    background: linear-gradient(90deg, rgba(14, 165, 233, 0.12), rgba(59, 130, 246, 0.04));
    box-shadow:
      inset 0 0 0 1px rgba(56, 189, 248, 0.3),
      0 4px 14px rgba(14, 165, 233, 0.08);
  }

  .dg-root--classic .dg-row-editing::before {
    background: rgba(248, 250, 252, 0.96);
    box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.32);
  }

  .dg-cell {
    position: relative;
    z-index: 1;
  }

  .dg-cell--primary {
    font-weight: 600;
    color: #0f172a;
  }

  .dg-cell--primary::before {
    content: '';
    position: absolute;
    left: 2px;
    top: 8px;
    bottom: 8px;
    width: 3px;
    border-radius: 999px;
    background: rgba(59, 130, 246, 0.22);
    pointer-events: none;
  }

  .dg-cell--editing {
    z-index: 12;
    border-radius: 12px;
    background: rgba(239, 246, 255, 0.78);
    box-shadow: inset 0 0 0 1px rgba(125, 211, 252, 0.7);
  }

  .dg-root--classic .dg-cell--editing {
    background: rgba(248, 250, 252, 0.96);
    box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.38);
  }

  .dg-sticky-check {
    position: sticky;
    left: 0;
    z-index: 7;
    background: rgba(255, 255, 255, 0.98);
    box-shadow: inset -1px 0 0 var(--dg-border);
  }

  .dg-root--classic .dg-sticky-check,
  .dg-root--classic .dg-sticky-first-col {
    background: rgba(255, 255, 255, 0.98);
  }

  .dg-header-check.dg-sticky-check {
    z-index: 11;
  }

  .dg-header-cell.dg-sticky-first-col {
    z-index: 10;
  }

  .dg-sticky-first-col {
    position: sticky;
    left: 40px;
    z-index: 6;
    background: rgba(255, 255, 255, 0.98);
    box-shadow: inset -1px 0 0 var(--dg-border);
  }

  .dg-actions {
    padding-left: 8px;
    border-radius: 12px;
    background:
      linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.88) 18%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.92), rgba(248, 250, 252, 0.9));
  }

  .dg-root--classic .dg-actions {
    background:
      linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.92) 18%), rgba(255, 255, 255, 0.98);
  }

  .dg-actions--highlight {
    box-shadow: inset 0 0 0 1px rgba(147, 197, 253, 0.45);
  }

  .dg-root--classic .dg-actions--highlight {
    box-shadow: inset 0 0 0 1px rgba(203, 213, 225, 0.92);
  }

  .dg-action-btn {
    border: 1px solid rgba(226, 232, 240, 0.85);
    background: rgba(255, 255, 255, 0.88);
    opacity: 0.72;
    transition:
      opacity 0.2s ease,
      transform 0.2s ease,
      border-color 0.2s ease,
      color 0.2s ease,
      background-color 0.2s ease,
      box-shadow 0.2s ease;
  }

  .dg-row:hover .dg-action-btn {
    opacity: 1;
    transform: translateY(-1px);
  }

  .dg-action-btn--hot {
    opacity: 1;
    border-color: rgba(147, 197, 253, 0.88);
    background: rgba(239, 246, 255, 0.95);
    box-shadow: 0 6px 16px rgba(59, 130, 246, 0.12);
  }

  .dg-root--classic .dg-action-btn--hot {
    border-color: rgba(203, 213, 225, 0.92);
    background: rgba(248, 250, 252, 0.96);
    box-shadow: 0 4px 12px rgba(15, 23, 42, 0.06);
    color: #334155;
  }

  .dg-action-btn--danger:hover {
    border-color: rgba(248, 113, 113, 0.42);
    color: #dc2626;
    background: rgba(254, 242, 242, 0.85);
  }

  .dg-inline-input {
    border-color: rgba(59, 130, 246, 0.35);
    box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.08);
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(239, 246, 255, 0.92));
  }

  .dg-state {
    background: radial-gradient(circle at top, rgba(191, 219, 254, 0.15), transparent 40%);
  }

  .dg-root--classic .dg-search-btn {
    box-shadow: none;
  }

  .dg-root--classic .dg-state {
    background: none;
  }

  .dg-state-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: var(--dg-ink);
  }

  .dg-state-subtitle {
    margin: 4px 0 12px;
    font-size: 12px;
    color: var(--dg-muted);
  }

  .dg-state--loading .dg-state-title {
    font-size: 14px;
  }

  .dg-state--loading .dg-state-subtitle {
    margin: 1px 0 0;
  }

  .dg-empty-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    border-radius: 20px;
    background: rgba(241, 245, 249, 0.92);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.85);
  }

  .dg-warning {
    background: linear-gradient(135deg, rgba(254, 243, 199, 0.92), rgba(255, 251, 235, 0.96));
  }

  :deep(.dark) .dg-root {
    --dg-border: rgba(51, 65, 85, 0.88);
    --dg-border-strong: rgba(71, 85, 105, 0.95);
    --dg-surface: rgba(15, 23, 42, 0.9);
    --dg-surface-soft: rgba(15, 23, 42, 0.82);
    --dg-ink: #f8fafc;
    --dg-muted: #94a3b8;
    --dg-brand-soft: rgba(59, 130, 246, 0.18);
    --dg-brand-border: rgba(59, 130, 246, 0.22);
  }

  :deep(.dark) .dg-toolbar {
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.16), transparent 34%),
      linear-gradient(180deg, rgba(15, 23, 42, 0.96), rgba(15, 23, 42, 0.88));
    box-shadow:
      0 18px 34px rgba(2, 6, 23, 0.28),
      inset 0 1px 0 rgba(148, 163, 184, 0.05);
  }

  :deep(.dark) .dg-root--classic .dg-toolbar {
    background: transparent;
    box-shadow: none;
  }

  :deep(.dark) .dg-column-popover {
    border-color: var(--dg-border);
    background: rgba(15, 23, 42, 0.97);
    box-shadow:
      0 18px 36px rgba(2, 6, 23, 0.34),
      inset 0 1px 0 rgba(148, 163, 184, 0.06);
  }

  :deep(.dark) .dg-column-popover-hint {
    color: #fbbf24;
  }

  :deep(.dark) .dg-column-item:hover {
    background: rgba(30, 41, 59, 0.88);
  }

  :deep(.dark) .dg-column-action-btn {
    border-color: rgba(71, 85, 105, 0.78);
    background: rgba(15, 23, 42, 0.82);
    color: #94a3b8;
  }

  :deep(.dark) .dg-column-action-btn:hover:not(:disabled) {
    border-color: rgba(100, 116, 139, 0.85);
    color: #e2e8f0;
    background: rgba(30, 41, 59, 0.9);
  }

  :deep(.dark) .dg-column-width-wrap {
    color: #94a3b8;
  }

  :deep(.dark) .dg-column-width-input {
    border-color: rgba(71, 85, 105, 0.78);
    background: rgba(15, 23, 42, 0.82);
    color: #e2e8f0;
  }

  :deep(.dark) .dg-column-item-tag {
    background: rgba(217, 119, 6, 0.26);
    color: #fde68a;
  }

  :deep(.dark) .dg-chip--active {
    border-color: rgba(59, 130, 246, 0.38);
    background: rgba(30, 64, 175, 0.24);
    color: #93c5fd;
    box-shadow: inset 0 0 0 1px rgba(59, 130, 246, 0.26);
  }

  :deep(.dark) .dg-chip--stored::after {
    background: rgba(96, 165, 250, 0.85);
    box-shadow: 0 0 0 2px rgba(30, 64, 175, 0.22);
  }

  :deep(.dark) .dg-batchbar {
    border-color: rgba(59, 130, 246, 0.24);
    background: linear-gradient(135deg, rgba(30, 64, 175, 0.3), rgba(15, 23, 42, 0.9));
    box-shadow: 0 14px 28px rgba(2, 6, 23, 0.2);
  }

  :deep(.dark) .dg-batchbar::before {
    background: radial-gradient(circle, rgba(56, 189, 248, 0.24), rgba(56, 189, 248, 0));
  }

  :deep(.dark) .dg-batchbar-pill {
    border-color: rgba(59, 130, 246, 0.38);
    background: rgba(30, 41, 59, 0.86);
    color: #93c5fd;
  }

  :deep(.dark) .dg-batchbar-count {
    background: linear-gradient(145deg, rgba(59, 130, 246, 0.9), rgba(37, 99, 235, 0.95));
    color: #eff6ff;
    box-shadow: 0 10px 18px rgba(2, 6, 23, 0.3);
  }

  :deep(.dark) .dg-batchbar-title {
    color: #bfdbfe;
  }

  :deep(.dark) .dg-batchbar-desc {
    color: #93c5fd;
  }

  :deep(.dark) .dg-batchbar-btn {
    border-color: rgba(71, 85, 105, 0.86);
    background: rgba(15, 23, 42, 0.86);
    color: #cbd5e1;
  }

  :deep(.dark) .dg-batchbar-btn:hover {
    border-color: rgba(59, 130, 246, 0.45);
    background: rgba(30, 41, 59, 0.88);
    color: #bfdbfe;
  }

  :deep(.dark) .dg-batchbar-btn--danger {
    border-color: rgba(239, 68, 68, 0.35);
    background: rgba(127, 29, 29, 0.24);
    color: #fca5a5;
  }

  :deep(.dark) .dg-batchbar-btn--danger:hover {
    border-color: rgba(248, 113, 113, 0.5);
    background: rgba(127, 29, 29, 0.32);
    color: #fecaca;
  }

  :deep(.dark) .dg-batchbar-btn--primary {
    border-color: rgba(248, 113, 113, 0.52);
    background: linear-gradient(145deg, rgba(185, 28, 28, 0.86), rgba(220, 38, 38, 0.92));
    color: #fee2e2;
    box-shadow:
      0 10px 20px rgba(127, 29, 29, 0.38),
      inset 0 1px 0 rgba(254, 202, 202, 0.24);
  }

  :deep(.dark) .dg-batchbar-btn--primary:hover {
    border-color: rgba(252, 165, 165, 0.7);
    background: linear-gradient(145deg, rgba(153, 27, 27, 0.9), rgba(185, 28, 28, 0.94));
    color: #fef2f2;
  }

  :deep(.dark) .dg-batchbar-btn--recover {
    border-color: rgba(96, 165, 250, 0.46);
    background: rgba(30, 64, 175, 0.26);
    color: #bfdbfe;
  }

  :deep(.dark) .dg-batchbar-btn--recover:hover {
    border-color: rgba(125, 211, 252, 0.58);
    background: rgba(30, 58, 138, 0.42);
    color: #dbeafe;
  }

  :deep(.dark) .dg-toolbar-context {
    border-color: rgba(51, 65, 85, 0.84);
    background:
      radial-gradient(circle at top left, rgba(30, 64, 175, 0.22), transparent 38%),
      linear-gradient(180deg, rgba(15, 23, 42, 0.94), rgba(15, 23, 42, 0.88));
    box-shadow:
      0 16px 28px rgba(2, 6, 23, 0.22),
      inset 0 1px 0 rgba(148, 163, 184, 0.04);
  }

  :deep(.dark) .dg-toolbar-context-kicker {
    background: rgba(30, 64, 175, 0.28);
    color: #bfdbfe;
  }

  :deep(.dark) .dg-toolbar-context-title {
    color: #f8fafc;
  }

  :deep(.dark) .dg-toolbar-context-status--ready {
    background: rgba(16, 185, 129, 0.18);
    border-color: rgba(16, 185, 129, 0.3);
    color: #6ee7b7;
  }

  :deep(.dark) .dg-toolbar-context-status--active {
    background: rgba(59, 130, 246, 0.22);
    border-color: rgba(59, 130, 246, 0.34);
    color: #93c5fd;
  }

  :deep(.dark) .dg-toolbar-context-status--loading {
    background: rgba(14, 165, 233, 0.22);
    border-color: rgba(14, 165, 233, 0.36);
    color: #7dd3fc;
  }

  :deep(.dark) .dg-toolbar-context-status--warning {
    background: rgba(245, 158, 11, 0.2);
    border-color: rgba(245, 158, 11, 0.36);
    color: #fcd34d;
  }

  :deep(.dark) .dg-toolbar-context-status--error {
    background: rgba(248, 113, 113, 0.2);
    border-color: rgba(248, 113, 113, 0.35);
    color: #fca5a5;
  }

  :deep(.dark) .dg-toolbar-context-desc {
    color: #94a3b8;
  }

  :deep(.dark) .dg-toolbar-context-pill {
    border-color: rgba(71, 85, 105, 0.84);
    background: rgba(15, 23, 42, 0.84);
    color: #cbd5e1;
  }

  :deep(.dark) .dg-toolbar-context-pill--primary {
    border-color: rgba(59, 130, 246, 0.34);
    background: rgba(30, 64, 175, 0.24);
    color: #93c5fd;
  }

  :deep(.dark) .dg-toolbar-context-pill--active {
    border-color: rgba(14, 165, 233, 0.34);
    background: rgba(8, 47, 73, 0.6);
    color: #7dd3fc;
  }

  :deep(.dark) .dg-toolbar-context-pill--warning {
    border-color: rgba(245, 158, 11, 0.36);
    background: rgba(146, 64, 14, 0.32);
    color: #fcd34d;
  }

  :deep(.dark) .dg-toolbar-context-pill--stored {
    border-color: rgba(129, 140, 248, 0.32);
    background: rgba(49, 46, 129, 0.56);
    color: #c7d2fe;
  }

  :deep(.dark) .dg-table-shell {
    background: linear-gradient(180deg, rgba(15, 23, 42, 0.98), rgba(15, 23, 42, 0.92));
    box-shadow:
      0 26px 52px rgba(2, 6, 23, 0.28),
      inset 0 1px 0 rgba(148, 163, 184, 0.04);
  }

  :deep(.dark) .dg-root--classic .dg-table-shell,
  :deep(.dark) .dg-root--classic .dg-controls,
  :deep(.dark) .dg-root--classic .dg-header-row {
    background: rgba(15, 23, 42, 0.94);
    box-shadow: inset 0 -1px 0 rgba(51, 65, 85, 0.9);
  }

  :deep(.dark) .dg-canvas-head {
    background:
      radial-gradient(circle at top right, rgba(14, 165, 233, 0.16), transparent 40%),
      linear-gradient(180deg, rgba(15, 23, 42, 0.96), rgba(15, 23, 42, 0.92));
  }

  :deep(.dark) .dg-canvas-kicker {
    color: #7dd3fc;
  }

  :deep(.dark) .dg-canvas-status--ready {
    background: rgba(16, 185, 129, 0.18);
    border-color: rgba(16, 185, 129, 0.3);
    color: #6ee7b7;
  }

  :deep(.dark) .dg-canvas-status--active {
    background: rgba(59, 130, 246, 0.2);
    border-color: rgba(59, 130, 246, 0.34);
    color: #93c5fd;
  }

  :deep(.dark) .dg-canvas-status--loading {
    background: rgba(14, 165, 233, 0.2);
    border-color: rgba(14, 165, 233, 0.36);
    color: #7dd3fc;
  }

  :deep(.dark) .dg-canvas-status--warning {
    background: rgba(245, 158, 11, 0.2);
    border-color: rgba(245, 158, 11, 0.35);
    color: #fcd34d;
  }

  :deep(.dark) .dg-canvas-status--error {
    background: rgba(248, 113, 113, 0.2);
    border-color: rgba(248, 113, 113, 0.35);
    color: #fca5a5;
  }

  :deep(.dark) .dg-canvas-metric {
    border-color: var(--dg-border);
    background: rgba(15, 23, 42, 0.78);
  }

  :deep(.dark) .dg-controls,
  :deep(.dark) .dg-header-row {
    background: linear-gradient(180deg, rgba(15, 23, 42, 0.96), rgba(15, 23, 42, 0.92));
  }

  :deep(.dark) .dg-controls-state {
    border-color: rgba(59, 130, 246, 0.34);
    background: rgba(30, 64, 175, 0.24);
    color: #93c5fd;
  }

  :deep(.dark) .dg-root--classic .dg-controls-state {
    border-color: rgba(71, 85, 105, 0.88);
    background: rgba(30, 41, 59, 0.92);
    color: #cbd5e1;
  }

  :deep(.dark) .dg-header-context {
    background: linear-gradient(180deg, rgba(15, 23, 42, 0.92), rgba(15, 23, 42, 0.86));
  }

  :deep(.dark) .dg-header-context-chip {
    border-color: rgba(51, 65, 85, 0.88);
    background: rgba(15, 23, 42, 0.86);
    color: #94a3b8;
  }

  :deep(.dark) .dg-header-context-chip-value {
    color: #e2e8f0;
  }

  :deep(.dark) .dg-header-context-chip--primary {
    border-color: rgba(59, 130, 246, 0.34);
    background: rgba(30, 64, 175, 0.26);
    color: #93c5fd;
  }

  :deep(.dark) .dg-header-context-chip--active-sort {
    border-color: rgba(14, 165, 233, 0.38);
    background: rgba(8, 47, 73, 0.62);
    color: #7dd3fc;
  }

  :deep(.dark) .dg-header-context-chip--actions {
    color: #cbd5e1;
  }

  :deep(.dark) .dg-header-context-chip--page {
    color: #cbd5e1;
  }

  :deep(.dark) .dg-header-context-chip--selection {
    border-color: rgba(59, 130, 246, 0.38);
    background: rgba(30, 64, 175, 0.26);
    color: #93c5fd;
  }

  :deep(.dark) .dg-header-cell--sortable:hover .dg-sort-trigger:not(.dg-sort-trigger--active) {
    color: #bfdbfe;
    background: rgba(30, 64, 175, 0.28);
    box-shadow: inset 0 0 0 1px rgba(96, 165, 250, 0.4);
  }

  :deep(.dark) .dg-header-cell--sorted {
    background: linear-gradient(180deg, rgba(30, 64, 175, 0.26), rgba(15, 23, 42, 0.08));
  }

  :deep(.dark) .dg-root--classic .dg-header-cell--sorted,
  :deep(.dark) .dg-root--classic .dg-sort-trigger--active {
    background: rgba(30, 41, 59, 0.94);
    color: #e2e8f0;
    box-shadow: inset 0 0 0 1px rgba(71, 85, 105, 0.88);
  }

  :deep(.dark) .dg-sort-trigger--active {
    color: #93c5fd;
    background: rgba(30, 64, 175, 0.22);
    box-shadow: inset 0 0 0 1px rgba(59, 130, 246, 0.34);
  }

  :deep(.dark) .dg-sort-trigger-icon {
    background: rgba(30, 64, 175, 0.42);
    color: #bfdbfe;
  }

  :deep(.dark) .dg-root--classic .dg-sort-trigger--active::after {
    background: rgba(148, 163, 184, 0.5);
  }

  :deep(.dark) .dg-root--classic .dg-sort-trigger-icon {
    background: rgba(51, 65, 85, 0.88);
    color: #cbd5e1;
  }

  :deep(.dark) .dg-header-cell--actions::before {
    background: rgba(71, 85, 105, 0.72);
  }

  :deep(.dark) .dg-header-label {
    color: #cbd5e1;
  }

  :deep(.dark) .dg-header-label-meta {
    background: rgba(30, 41, 59, 0.92);
    color: #94a3b8;
  }

  :deep(.dark) .dg-header-label-meta--active {
    background: rgba(30, 64, 175, 0.32);
    color: #bfdbfe;
  }

  :deep(.dark) .dg-header-actions-label {
    border-color: rgba(71, 85, 105, 0.78);
    background: rgba(15, 23, 42, 0.82);
    color: #cbd5e1;
  }

  :deep(.dark) .dg-header-actions-icon {
    border-color: rgba(148, 163, 184, 0.56);
    background: radial-gradient(circle at center, rgba(148, 163, 184, 0.78) 1px, transparent 1px)
      center center / 3px 3px;
  }

  :deep(.dark) .dg-primary-key-pill {
    color: #93c5fd;
    background: rgba(30, 64, 175, 0.26);
    border-color: rgba(59, 130, 246, 0.34);
  }

  :deep(.dark) .dg-root--classic .dg-primary-key-pill {
    border-color: rgba(71, 85, 105, 0.88);
    background: rgba(30, 41, 59, 0.92);
    color: #e2e8f0;
  }

  :deep(.dark) .dg-cell--primary {
    color: #e2e8f0;
  }

  :deep(.dark) .dg-cell--primary::before {
    background: rgba(96, 165, 250, 0.42);
  }

  :deep(.dark) .dg-root--classic .dg-header-cell--primary::after,
  :deep(.dark) .dg-root--classic .dg-cell--primary::before {
    background: rgba(148, 163, 184, 0.38);
  }

  :deep(.dark) .dg-cell--editing {
    background: rgba(30, 41, 59, 0.86);
    box-shadow: inset 0 0 0 1px rgba(56, 189, 248, 0.38);
  }

  :deep(.dark) .dg-root--classic .dg-row:hover::before {
    background: rgba(30, 41, 59, 0.72);
    box-shadow: inset 0 0 0 1px rgba(71, 85, 105, 0.72);
  }

  :deep(.dark) .dg-root--classic .dg-row-selected::before {
    background: rgba(30, 41, 59, 0.92);
    box-shadow: inset 0 0 0 1px rgba(100, 116, 139, 0.36);
  }

  :deep(.dark) .dg-root--classic .dg-row-editing::before,
  :deep(.dark) .dg-root--classic .dg-cell--editing {
    background: rgba(30, 41, 59, 0.94);
    box-shadow: inset 0 0 0 1px rgba(100, 116, 139, 0.4);
  }

  :deep(.dark) .dg-sticky-check {
    background: linear-gradient(90deg, rgba(15, 23, 42, 0.98), rgba(15, 23, 42, 0.93));
  }

  :deep(.dark) .dg-sticky-first-col {
    background: linear-gradient(90deg, rgba(15, 23, 42, 0.98), rgba(15, 23, 42, 0.9));
  }

  :deep(.dark) .dg-root--classic .dg-sticky-check,
  :deep(.dark) .dg-root--classic .dg-sticky-first-col,
  :deep(.dark) .dg-root--classic .dg-actions {
    background: rgba(15, 23, 42, 0.96);
  }

  :deep(.dark) .dg-actions {
    background:
      linear-gradient(90deg, transparent, rgba(15, 23, 42, 0.84) 18%),
      linear-gradient(180deg, rgba(15, 23, 42, 0.92), rgba(15, 23, 42, 0.88));
  }

  :deep(.dark) .dg-actions--highlight {
    box-shadow: inset 0 0 0 1px rgba(59, 130, 246, 0.34);
  }

  :deep(.dark) .dg-root--classic .dg-actions--highlight {
    box-shadow: inset 0 0 0 1px rgba(71, 85, 105, 0.82);
  }

  :deep(.dark) .dg-action-btn {
    border-color: rgba(71, 85, 105, 0.8);
    background: rgba(15, 23, 42, 0.86);
    color: #94a3b8;
  }

  :deep(.dark) .dg-action-btn--hot {
    border-color: rgba(96, 165, 250, 0.42);
    background: rgba(30, 64, 175, 0.24);
    color: #bfdbfe;
    box-shadow: 0 8px 18px rgba(2, 6, 23, 0.34);
  }

  :deep(.dark) .dg-root--classic .dg-action-btn--hot {
    border-color: rgba(71, 85, 105, 0.88);
    background: rgba(30, 41, 59, 0.92);
    color: #e2e8f0;
    box-shadow: none;
  }

  :deep(.dark) .dg-action-btn--danger:hover {
    border-color: rgba(248, 113, 113, 0.5);
    color: #fca5a5;
    background: rgba(127, 29, 29, 0.26);
  }

  :deep(.dark) .dg-inline-input {
    background: linear-gradient(180deg, rgba(15, 23, 42, 0.92), rgba(30, 41, 59, 0.88));
  }

  :deep(.dark) .dg-search-input,
  :deep(.dark) .dg-page-size {
    background: rgba(2, 6, 23, 0.52);
    color: #e2e8f0;
  }

  :deep(.dark) .dg-row:nth-child(even) {
    background: rgba(15, 23, 42, 0.35);
  }

  :deep(.dark) .dg-row:hover::before {
    background: linear-gradient(90deg, rgba(30, 64, 175, 0.24), rgba(2, 6, 23, 0.02));
    box-shadow: inset 0 0 0 1px rgba(59, 130, 246, 0.2);
  }

  :deep(.dark) .dg-row-selected::before {
    background: linear-gradient(90deg, rgba(37, 99, 235, 0.22), rgba(2, 6, 23, 0.06));
    box-shadow: inset 0 0 0 1px rgba(96, 165, 250, 0.2);
  }

  :deep(.dark) .dg-row-editing::before {
    background: linear-gradient(90deg, rgba(14, 165, 233, 0.2), rgba(30, 64, 175, 0.12));
    box-shadow:
      inset 0 0 0 1px rgba(56, 189, 248, 0.28),
      0 10px 22px rgba(2, 6, 23, 0.28);
  }

  :deep(.dark) .dg-empty-icon {
    background: rgba(15, 23, 42, 0.9);
  }

  @media (max-width: 768px) {
    .dg-toolbar {
      flex-direction: column;
      align-items: stretch;
    }

    .dg-toolbar-main,
    .dg-toolbar-actions {
      width: 100%;
    }

    .dg-toolbar-main {
      flex-direction: column;
    }

    .dg-toolbar-context {
      min-width: 0;
    }

    .dg-toolbar,
    .dg-controls {
      padding-left: 14px;
      padding-right: 14px;
    }

    .dg-controls {
      flex-direction: column;
      align-items: stretch;
    }

    .dg-controls-state {
      max-width: none;
    }

    .dg-pagination {
      width: 100%;
      flex-wrap: wrap;
      justify-content: space-between;
    }

    .dg-batchbar {
      padding: 10px 12px;
    }

    .dg-batchbar-main,
    .dg-batchbar-actions {
      width: 100%;
    }

    .dg-batchbar-actions {
      justify-content: space-between;
    }

    .dg-batchbar-btn {
      flex: 1;
      justify-content: center;
    }

    .dg-canvas-head {
      padding-top: 14px;
      padding-bottom: 14px;
      border-radius: 16px 16px 0 0;
    }

    .dg-canvas-title {
      font-size: 16px;
    }

    .dg-canvas-metrics {
      grid-template-columns: repeat(2, minmax(0, 1fr));
      width: 100%;
    }

    .dg-row {
      min-height: 56px;
    }
  }
</style>
