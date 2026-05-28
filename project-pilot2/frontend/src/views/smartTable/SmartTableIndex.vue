<template>
  <div class="smart-table-container smart-table-workbench h-full flex">
    <!-- 左侧表格列表 -->
    <div
      class="st-sidebar-shell"
      :class="{ 'st-sidebar-shell--collapsed': isDesktopSidebarCollapsed }"
    >
      <SmartTableSidebar
        :tables="tables"
        :current-table-id="currentTableId"
        :loading="listLoading"
        :mobile-mode="false"
        :mobile-visible="false"
        @create-table="showCreateDialog = true"
        @select-table="selectTable"
        @close-mobile="closeMobileTablePanel"
        @toggle-collapse="toggleDesktopSidebarCollapse"
        @table-context-menu="openTableContextMenu"
      />
    </div>

    <!-- 右侧内容区 -->
    <div
      class="flex-1 flex flex-col overflow-hidden st-surface relative"
      data-tour="smart-table-workspace"
    >
      <button
        v-if="isDesktopSidebarCollapsed && !isMobileWorkbench"
        type="button"
        class="st-sidebar-reopen-btn"
        aria-label="展开侧边栏"
        @click="openDesktopSidebar"
      >
        <i class="fas fa-chevron-right"></i>
      </button>
      <!-- 详情加载 — 骨架屏 -->
      <div v-if="detailLoading" class="st-detail-loading-overlay">
        <!-- skeleton toolbar -->
        <div class="st-skel-toolbar">
          <div class="st-skel st-skel--sm st-skel--w20"></div>
          <div class="st-skel st-skel--sm st-skel--w16"></div>
          <div class="st-skel st-skel--sm st-skel--w16"></div>
          <div class="st-skel-spacer"></div>
          <div class="st-skel st-skel--md st-skel--w48"></div>
        </div>
        <!-- skeleton rows -->
        <div class="st-skel-body">
          <div v-for="n in 8" :key="n" class="st-skel-row">
            <div class="st-skel st-skel--xs st-skel--sq"></div>
            <div class="st-skel st-skel--xs" :style="{ width: 100 + (n % 3) * 40 + 'px' }"></div>
            <div class="st-skel st-skel--xs st-skel--w24"></div>
            <div class="st-skel st-skel--xs st-skel--w16"></div>
            <div class="st-skel st-skel--pill st-skel--w14"></div>
            <div class="st-skel-spacer"></div>
            <div class="st-skel st-skel--xs st-skel--w20"></div>
          </div>
        </div>
      </div>

      <div class="st-mobile-workbench-entry">
        <button
          type="button"
          class="st-mobile-entry-btn st-mobile-entry-btn--primary"
          aria-label="打开表格列表"
          @click="openMobileTablePanel"
        >
          <span class="icon-table text-[13px]"></span>
          <div class="st-mobile-entry-copy">
            <span class="st-mobile-entry-label">当前表格</span>
            <strong class="st-mobile-entry-value">{{ currentTableLabel }}</strong>
          </div>
        </button>
        <button
          type="button"
          class="st-mobile-entry-add"
          aria-label="新建表格"
          @click="openCreateTableFromMobile"
        >
          <span class="icon-add text-sm"></span>
        </button>
      </div>

      <div
        v-if="showSmartTableEntryTip"
        class="st-entry-tip"
        :class="{ 'st-entry-tip--empty': !currentTableId || !tableData }"
      >
        <div class="st-entry-tip-copy">
          <span class="st-entry-tip-kicker">当前提示</span>
          <strong class="st-entry-tip-title">{{ smartTableEntryTip.title }}</strong>
        </div>
        <div class="st-entry-tip-actions">
          <button
            v-if="smartTableEntryTip.primaryAction"
            type="button"
            class="st-entry-tip-btn st-entry-tip-btn--primary"
            @click="smartTableEntryTip.primaryAction()"
          >
            {{ smartTableEntryTip.primaryLabel }}
          </button>
          <button
            v-if="smartTableEntryTip.secondaryAction"
            type="button"
            class="st-entry-tip-btn st-entry-tip-btn--ghost"
            @click="smartTableEntryTip.secondaryAction()"
          >
            {{ smartTableEntryTip.secondaryLabel }}
          </button>
          <button
            type="button"
            class="st-entry-tip-btn st-entry-tip-btn--ghost"
            @click="dismissSmartTableEntryTip"
          >
            收起
          </button>
        </div>
      </div>

      <template v-if="currentTableId && tableData">
        <!-- 飞书风格：ViewTabs + Toolbar 紧贴内容区，无装饰卡片 -->
        <div class="st-feishu-workspace">
          <div class="st-feishu-header">
            <SmartTableViewTabs
              :views="tableData.views"
              :current-view-id="currentViewId"
              :can-manage="canManageCurrentTable"
              :rename-request="viewRenameRequest"
              @activate-view="activateView"
              @view-context-menu="openViewContextMenu"
              @add-view-click="handleAddViewClick"
              @rename-view="handleRenameView"
            />
            <SmartTableToolbar
              :search-keyword="searchKeyword"
              :can-manage="canManageCurrentTable"
              :is-viewer="isViewer"
              :active-filters="activeFilters"
              :active-sorts="activeSorts"
              :group-by-field="groupByField"
              :row-height="rowHeight"
              :can-undo="undoStack.length > 0"
              :can-redo="redoStack.length > 0"
              :has-ai-fields="hasAiFields"
              :ai-autofilling="aiAutofilling"
              :field-manager-active="showFieldManager"
              :cond-format-active="showCondFormatPanel || conditionalFormats.length > 0"
              :mobile-more-visible="showToolbarMoreSheet"
              :selected-rows="selectedRecords"
              :all-fields="normalizedFields"
              :hidden-fields="hiddenFieldKeys"
              @update:search-keyword="searchKeyword = $event"
              @open-share-dialog="openShareDialog"
              @show-filter-panel="showFilterPanel = true"
              @show-sort-panel="showSortPanel = true"
              @toggle-group-panel="showGroupPanel = !showGroupPanel"
              @set-row-height="setRowHeight"
              @toggle-field-manager="showFieldManager = !showFieldManager"
              @open-collection-form="openCollectionFormView"
              @export-data="exportData"
              @toggle-cond-format-panel="showCondFormatPanel = !showCondFormatPanel"
              @undo="handleUndo"
              @redo="handleRedo"
              @show-automation-panel="showAutomationPanel = true"
              @show-data-sync-panel="handleShowDataSyncPanel"
              @show-ai-insight-panel="showAiInsightPanel = true"
              @batch-ai-autofill="handleBatchAiAutofill"
              @clear-selection="clearSelectedRecords"
              @batch-delete="batchDelete"
              @open-record-dialog="openRecordDialog()"
              @update:mobile-more-visible="showToolbarMoreSheet = $event"
              @toggle-field-visibility="toggleFieldVisibility"
            />
          </div>

          <!-- 主内容区域 -->
          <div class="flex-1 overflow-hidden flex st-feishu-body">
            <!-- 表格/看板/表单视图 -->
            <div class="flex-1 overflow-hidden">
              <!-- 表格视图 -->
              <div
                v-if="currentView?.viewType === 'grid'"
                class="h-full flex flex-col st-grid-surface"
              >
                <!-- Canvas Grid 渲染 -->
                <GridCanvas
                  v-if="tableData && tableData.fields"
                  :fields="visibleGridFields"
                  :records="gridCanvasRows"
                  :row-height="rowHeight"
                  :active-cell="activeCanvasCell"
                  :selected-records="new Set(selectedRecords)"
                  :frozen-cols="frozenFields"
                  :column-width-map="gridColumnWidthMap"
                  :comment-count-map="{}"
                  :row-controls="[{ type: 'checkbox' }]"
                  :row-index-visible="false"
                  @cell-click="handleCanvasCellClick"
                  @cell-dbl-click="handleCanvasCellDblClick"
                  @header-click="handleCanvasHeaderClick"
                  @header-dbl-click="handleCanvasHeaderDblClick"
                  @row-select="handleCanvasRowSelect"
                  @column-resize="handleCanvasColumnResize"
                  @cell-edit="handleCanvasCellEdit"
                />

                <div class="st-workbench-footer">
                  <div
                    class="st-status-bar flex items-center justify-between px-3 py-1.5 text-xs"
                    :class="{ 'st-status-bar--active': selectedRecords.length > 0 }"
                  >
                    <div class="st-status-main">
                      <span class="st-status-mode-pill">
                        {{ selectedRecords.length > 0 ? '批量模式' : currentViewDescriptor.label }}
                      </span>
                      <strong class="st-status-inline-title">
                        {{ filteredGridData.length }} 条记录
                      </strong>
                      <span class="st-status-inline-meta">
                        {{ tableData.fields.length }} 列 · {{ rowHeightLabel }}密度
                      </span>
                      <div class="st-status-inline-pills">
                        <span v-if="activeFilters.length" class="st-status-meta-pill">
                          {{ activeFilters.length }} 个筛选
                        </span>
                        <span v-if="activeSorts.length" class="st-status-meta-pill">
                          {{ activeSorts.length }} 个排序
                        </span>
                        <span v-if="groupByField" class="st-status-meta-pill">
                          按 {{ groupedViewFieldLabel || '字段' }} 分组
                        </span>
                      </div>
                    </div>
                    <div class="st-status-actions">
                      <div v-if="selectedRecords.length > 0" class="st-status-action-groups">
                        <span class="st-status-selection-pill st-status-selection-pill--count">
                          已选 {{ selectedRecords.length }}
                        </span>
                        <button class="st-status-secondary-btn" @click="clearSelectedRecords">
                          取消选择
                        </button>
                        <button
                          v-if="canManageCurrentTable"
                          class="st-status-delete-btn"
                          @click="batchDelete"
                        >
                          批量删除
                        </button>
                      </div>
                      <div v-else class="st-status-meta">
                        <button
                          type="button"
                          class="st-status-ghost-btn"
                          @click="showFieldManager = true"
                        >
                          字段
                        </button>
                        <button
                          v-if="canManageCurrentTable"
                          type="button"
                          class="st-status-ghost-btn st-status-ghost-btn--primary"
                          @click="openRecordDialog()"
                        >
                          新建
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 看板视图 -->
              <div
                v-else-if="currentView?.viewType === 'kanban'"
                class="st-view-scene st-view-scene--kanban h-full overflow-hidden"
              >
                <div class="st-scene-body st-scene-body--kanban">
                  <div v-if="!kanbanOptions.length" class="st-scene-empty">
                    <div class="st-scene-empty-icon icon-kanban"></div>
                    <div class="st-scene-empty-copy">
                      <strong class="st-scene-empty-title">还没有可用的流程列</strong>
                      <p class="st-scene-empty-desc">
                        先为分组字段配置选项，看板才会生成可拖拽的状态泳道。
                      </p>
                    </div>
                    <div class="st-scene-empty-pills">
                      <span class="st-scene-empty-pill">推荐字段 · 状态</span>
                      <span class="st-scene-empty-pill">推荐字段 · 阶段</span>
                      <span class="st-scene-empty-pill">推荐字段 · 负责人</span>
                    </div>
                    <div class="st-scene-empty-actions">
                      <button
                        v-if="canManageCurrentTable"
                        type="button"
                        class="st-grid-empty-btn st-grid-empty-btn--primary"
                        @click="showFieldManager = true"
                      >
                        配置字段
                      </button>
                    </div>
                  </div>
                  <div class="st-kanban-lanes">
                    <div
                      v-for="option in kanbanOptions"
                      :key="option.id"
                      class="st-kanban-column"
                      @dragover.prevent
                      @dragenter.prevent
                      @drop="onKanbanDrop($event, option.id)"
                    >
                      <div class="kb-col-header" :style="{ '--kb-color': option.color }">
                        <div class="kb-col-header-left">
                          <span class="kb-col-dot" :style="{ background: option.color }"></span>
                          <span class="kb-col-name">
                            {{ option.name }}
                          </span>
                        </div>
                        <span class="kb-col-count">
                          {{ getKanbanRecords(option.id).length }}
                        </span>
                      </div>
                      <div class="st-kanban-column-body st-kb-scroll">
                        <div
                          v-if="getKanbanRecords(option.id).length === 0"
                          class="st-scene-inline-empty"
                        >
                          <span class="st-scene-inline-empty-icon icon-list"></span>
                          <span>当前列还没有记录，适合放置新的流程项。</span>
                        </div>
                        <div
                          v-for="preview in getKanbanPreviewRecords(option.id)"
                          :key="preview.record.id"
                          :draggable="canManageCurrentTable"
                          class="st-record-card st-record-card--kanban group/card"
                          @dragstart="onKanbanDragStart($event, preview.record)"
                          @click="openRecordDialog(preview.record)"
                        >
                          <div
                            class="st-record-card-accent"
                            :style="{ background: option.color }"
                          ></div>
                          <div class="st-record-card-body">
                            <div class="st-record-card-title">
                              {{ getRecordTitle(preview.record) }}
                            </div>
                            <div v-if="preview.fields.length" class="st-record-card-meta-list">
                              <template v-for="field in preview.fields" :key="field.id">
                                <div class="st-record-card-meta-row">
                                  <span class="st-record-card-meta-label">
                                    {{ field.name }}
                                  </span>
                                  <span class="st-record-card-meta-value">
                                    {{
                                      getFieldDisplayValue(
                                        field,
                                        preview.record.data?.[field.fieldKey]
                                      )
                                    }}
                                  </span>
                                </div>
                              </template>
                            </div>
                            <div v-else class="st-record-card-empty">暂无补充字段</div>
                            <div class="st-record-card-footer">
                              <span
                                v-if="preview.record.data?.field_date"
                                class="st-record-card-date"
                              >
                                {{ preview.record.data.field_date }}
                              </span>
                              <span v-else class="st-record-card-date st-record-card-date--muted">
                                未排期
                              </span>
                              <div class="st-record-card-actions">
                                <span class="st-record-card-action st-record-card-action--ghost">
                                  查看记录
                                </span>
                                <button
                                  v-if="canManageCurrentTable"
                                  type="button"
                                  class="st-record-card-action st-record-card-action--danger opacity-0 group-hover/card:opacity-100"
                                  aria-label="删除记录"
                                  @click.stop="deleteRecord(preview.record.id)"
                                >
                                  <svg width="12" height="12" viewBox="0 0 14 14" fill="none">
                                    <path
                                      d="M3 4.5h8M5.5 4.5V3a1 1 0 011-1h1a1 1 0 011 1v1.5M4.5 4.5v7a1 1 0 001 1h3a1 1 0 001-1v-7"
                                      stroke="currentColor"
                                      stroke-width="1.2"
                                      stroke-linecap="round"
                                      stroke-linejoin="round"
                                    />
                                  </svg>
                                </button>
                              </div>
                            </div>
                          </div>
                        </div>
                      </div>
                      <div class="p-1.5">
                        <button
                          v-if="canManageCurrentTable"
                          class="kb-add-btn"
                          @click="addRecordWithStatus(option.id)"
                        >
                          <svg width="12" height="12" viewBox="0 0 12 12" fill="none">
                            <path
                              d="M6 2v8M2 6h8"
                              stroke="currentColor"
                              stroke-width="1.3"
                              stroke-linecap="round"
                            />
                          </svg>
                          添加
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 收集表视图 -->
              <div
                v-else-if="currentView?.viewType === 'form'"
                class="st-view-scene st-view-scene--form h-full overflow-hidden"
              >
                <div class="st-scene-head">
                  <div class="st-scene-copy">
                    <h3 class="st-scene-title">做一个用户可填写的表单</h3>
                    <p class="st-scene-desc">把这张表转成填写页，用户提交后会自动生成新记录。</p>
                  </div>
                  <div class="st-scene-meta">
                    <span class="st-scene-meta-pill">{{ tableData.fields.length }} 个问题</span>
                    <span class="st-scene-meta-pill">
                      {{ canManageCurrentTable ? '可编辑并分享' : '仅可预览' }}
                    </span>
                  </div>
                </div>
                <div class="st-scene-insight-grid">
                  <article
                    v-for="item in currentSceneHighlights"
                    :key="`form-${item.label}`"
                    class="st-scene-insight-card"
                  >
                    <span class="st-scene-insight-label">{{ item.label }}</span>
                    <strong class="st-scene-insight-value">{{ item.value }}</strong>
                    <p class="st-scene-insight-hint">{{ item.hint }}</p>
                  </article>
                </div>
                <div class="st-scene-body st-scene-body--form">
                  <div class="st-form-scene-shell">
                    <FormCollectionView
                      :table-id="currentTableId"
                      :fields="tableData?.fields || []"
                    />
                  </div>
                </div>
              </div>

              <!-- 画廊视图 -->
              <div
                v-else-if="currentView?.viewType === 'gallery'"
                class="st-view-scene st-view-scene--gallery h-full overflow-hidden"
              >
                <div class="st-scene-head">
                  <div class="st-scene-copy">
                    <span class="st-scene-kicker">Gallery Canvas</span>
                    <h3 class="st-scene-title">以卡片方式浏览记录</h3>
                    <p class="st-scene-desc">{{ currentViewDescriptor.summary }}</p>
                  </div>
                  <div class="st-scene-meta">
                    <span class="st-scene-meta-pill">{{ filteredRecords.length }} 张卡片</span>
                    <span class="st-scene-meta-pill">视觉优先浏览</span>
                  </div>
                </div>
                <div class="st-scene-insight-grid">
                  <article
                    v-for="item in currentSceneHighlights"
                    :key="`gallery-${item.label}`"
                    class="st-scene-insight-card"
                  >
                    <span class="st-scene-insight-label">{{ item.label }}</span>
                    <strong class="st-scene-insight-value">{{ item.value }}</strong>
                    <p class="st-scene-insight-hint">{{ item.hint }}</p>
                  </article>
                </div>
                <section class="st-scene-strategy-strip">
                  <div class="st-scene-strategy-copy">
                    <span class="st-scene-strategy-kicker">Gallery Recipe</span>
                    <div class="st-scene-strategy-title-row">
                      <h4 class="st-scene-strategy-title">{{ sceneStrategyTitle }}</h4>
                      <span class="st-scene-strategy-badge">{{ sceneStrategyBadge }}</span>
                    </div>
                    <p class="st-scene-strategy-desc">{{ sceneStrategyDescription }}</p>
                    <div class="st-scene-strategy-pills">
                      <span
                        v-for="pill in sceneStrategyPills"
                        :key="`gallery-${pill.label}`"
                        class="st-scene-strategy-pill"
                        :class="`st-scene-strategy-pill--${pill.tone}`"
                      >
                        {{ pill.label }}
                      </span>
                    </div>
                  </div>
                  <div class="st-scene-strategy-main">
                    <div class="st-scene-strategy-cards">
                      <article
                        v-for="card in sceneStrategyCards"
                        :key="`gallery-${card.label}`"
                        class="st-scene-strategy-card"
                      >
                        <span class="st-scene-strategy-card-label">{{ card.label }}</span>
                        <strong class="st-scene-strategy-card-value">{{ card.value }}</strong>
                        <span class="st-scene-strategy-card-hint">{{ card.hint }}</span>
                      </article>
                    </div>
                    <div class="st-scene-strategy-actions">
                      <button
                        v-if="canManageCurrentTable"
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="openCardPreviewConfig"
                      >
                        视图配置
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFieldManager = true"
                      >
                        字段面板
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFilterPanel = true"
                      >
                        筛选工作台
                      </button>
                      <button
                        v-if="canManageCurrentTable"
                        type="button"
                        class="st-scene-strategy-btn st-scene-strategy-btn--primary"
                        @click="openRecordDialog()"
                      >
                        添加记录
                      </button>
                    </div>
                  </div>
                </section>
                <div class="st-scene-body st-scene-body--gallery">
                  <div v-if="!filteredRecords.length" class="st-scene-empty">
                    <div class="st-scene-empty-icon icon-gallery"></div>
                    <div class="st-scene-empty-copy">
                      <strong class="st-scene-empty-title">{{ galleryEmptyTitle }}</strong>
                      <p class="st-scene-empty-desc">{{ galleryEmptyDescription }}</p>
                    </div>
                    <div v-if="galleryEmptyPills.length" class="st-scene-empty-pills">
                      <span
                        v-for="pill in galleryEmptyPills"
                        :key="pill"
                        class="st-scene-empty-pill"
                      >
                        {{ pill }}
                      </span>
                    </div>
                    <div class="st-scene-empty-actions">
                      <button
                        v-if="galleryEmptyVariant === 'blank' && canManageCurrentTable"
                        type="button"
                        class="st-grid-empty-btn st-grid-empty-btn--primary"
                        @click="openRecordDialog()"
                      >
                        添加记录
                      </button>
                      <button
                        v-else-if="galleryEmptyVariant === 'filtered'"
                        type="button"
                        class="st-grid-empty-btn st-grid-empty-btn--primary"
                        @click="resetViewRecipe"
                      >
                        重置当前配方
                      </button>
                      <button
                        type="button"
                        class="st-grid-empty-btn"
                        @click="showFieldManager = true"
                      >
                        查看字段
                      </button>
                      <button
                        v-if="galleryEmptyVariant === 'filtered'"
                        type="button"
                        class="st-grid-empty-btn"
                        @click="showFilterPanel = true"
                      >
                        打开筛选工作台
                      </button>
                    </div>
                  </div>
                  <div class="st-gallery-grid">
                    <article
                      v-for="preview in galleryCardPreviews"
                      :key="preview.record.id"
                      class="st-record-card st-record-card--gallery"
                      @click="openRecordDialog(preview.record)"
                    >
                      <div
                        class="st-record-card-accent"
                        :style="{ background: getRecordAccentColor(preview.record) }"
                      ></div>
                      <div class="st-record-card-body st-gallery-card-body">
                        <div class="st-gallery-card-top">
                          <h4 class="st-record-card-title st-gallery-card-title">
                            {{ getRecordTitle(preview.record) }}
                          </h4>
                        </div>
                        <div
                          v-if="preview.fields.length"
                          class="st-record-card-meta-list st-gallery-card-meta-list"
                        >
                          <div
                            v-for="field in preview.fields"
                            :key="field.id"
                            class="st-record-card-meta-row st-gallery-card-meta-row"
                          >
                            <span class="st-record-card-meta-label st-gallery-card-meta-label">
                              {{ field.name }}
                            </span>
                            <span class="st-record-card-meta-value st-gallery-card-meta-value">
                              {{
                                getFieldDisplayValue(field, preview.record.data?.[field.fieldKey])
                              }}
                            </span>
                          </div>
                        </div>
                        <div v-else class="st-record-card-empty st-gallery-card-empty">
                          暂无补充字段
                        </div>
                        <div class="st-record-card-footer st-gallery-card-footer">
                          <span
                            v-if="preview.record.data?.field_date"
                            class="st-record-card-date st-gallery-card-date"
                          >
                            {{ preview.record.data.field_date }}
                          </span>
                          <span v-else class="st-record-card-date st-record-card-date--muted">
                            未设置日期
                          </span>
                          <span class="st-record-card-action st-record-card-action--ghost">
                            查看记录
                          </span>
                        </div>
                      </div>
                    </article>
                  </div>
                </div>
              </div>

              <!-- 分组视图 -->
              <div
                v-else-if="currentView?.viewType === 'grouped'"
                class="st-view-scene st-view-scene--grouped h-full overflow-hidden"
              >
                <div class="st-scene-head">
                  <div class="st-scene-copy">
                    <span class="st-scene-kicker">Grouped Canvas</span>
                    <h3 class="st-scene-title">围绕字段聚合浏览记录</h3>
                    <p class="st-scene-desc">{{ currentViewDescriptor.summary }}</p>
                  </div>
                  <div class="st-scene-meta st-scene-meta--control">
                    <label class="st-scene-select-label">分组字段</label>
                    <select
                      v-model="groupedViewField"
                      class="st-scene-select"
                      :disabled="!canManageCurrentTable"
                      @change="handleGroupedViewFieldChange($event.target.value)"
                    >
                      <option
                        v-for="field in currentViewGroupableFields"
                        :key="field.id"
                        :value="field.fieldKey"
                      >
                        {{ field.name }}
                      </option>
                    </select>
                  </div>
                </div>
                <div class="st-scene-insight-grid">
                  <article
                    v-for="item in currentSceneHighlights"
                    :key="`grouped-${item.label}`"
                    class="st-scene-insight-card"
                  >
                    <span class="st-scene-insight-label">{{ item.label }}</span>
                    <strong class="st-scene-insight-value">{{ item.value }}</strong>
                    <p class="st-scene-insight-hint">{{ item.hint }}</p>
                  </article>
                </div>
                <section class="st-scene-strategy-strip">
                  <div class="st-scene-strategy-copy">
                    <span class="st-scene-strategy-kicker">Grouped Recipe</span>
                    <div class="st-scene-strategy-title-row">
                      <h4 class="st-scene-strategy-title">{{ sceneStrategyTitle }}</h4>
                      <span class="st-scene-strategy-badge">{{ sceneStrategyBadge }}</span>
                    </div>
                    <p class="st-scene-strategy-desc">{{ sceneStrategyDescription }}</p>
                    <div class="st-scene-strategy-pills">
                      <span
                        v-for="pill in sceneStrategyPills"
                        :key="`grouped-${pill.label}`"
                        class="st-scene-strategy-pill"
                        :class="`st-scene-strategy-pill--${pill.tone}`"
                      >
                        {{ pill.label }}
                      </span>
                    </div>
                  </div>
                  <div class="st-scene-strategy-main">
                    <div class="st-scene-strategy-cards">
                      <article
                        v-for="card in sceneStrategyCards"
                        :key="`grouped-${card.label}`"
                        class="st-scene-strategy-card"
                      >
                        <span class="st-scene-strategy-card-label">{{ card.label }}</span>
                        <strong class="st-scene-strategy-card-value">{{ card.value }}</strong>
                        <span class="st-scene-strategy-card-hint">{{ card.hint }}</span>
                      </article>
                    </div>
                    <div class="st-scene-strategy-actions">
                      <button
                        v-if="canManageCurrentTable"
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="openCardPreviewConfig"
                      >
                        视图配置
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showGroupPanel = true"
                      >
                        分组工作台
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFilterPanel = true"
                      >
                        筛选工作台
                      </button>
                      <button
                        v-if="canManageCurrentTable"
                        type="button"
                        class="st-scene-strategy-btn st-scene-strategy-btn--primary"
                        @click="openRecordDialog()"
                      >
                        添加记录
                      </button>
                    </div>
                  </div>
                </section>
                <div class="st-scene-body st-scene-body--grouped">
                  <div class="st-group-list">
                    <section
                      v-for="group in groupedPreviewRecords"
                      :key="group.key"
                      class="st-group-section"
                    >
                      <button
                        type="button"
                        class="st-group-head"
                        @click="toggleGroupCollapse(group.key)"
                      >
                        <div class="st-group-head-copy">
                          <span
                            class="st-group-chevron"
                            :class="{ 'st-group-chevron--collapsed': isGroupCollapsed(group.key) }"
                          >
                            ▼
                          </span>
                          <div class="st-group-head-text">
                            <span class="st-group-head-label">{{ group.label }}</span>
                            <span class="st-group-head-desc">
                              按 {{ groupedViewFieldLabel || '当前字段' }} 聚合
                            </span>
                          </div>
                        </div>
                        <span class="st-group-count">{{ group.records.length }}</span>
                      </button>
                      <div v-if="!isGroupCollapsed(group.key)" class="st-group-cards">
                        <article
                          v-for="preview in group.previews"
                          :key="preview.record.id"
                          class="st-record-card st-record-card--grouped"
                          @click="openRecordDialog(preview.record)"
                        >
                          <div
                            class="st-record-card-accent st-record-card-accent--soft"
                            :style="{ background: getRecordAccentColor(preview.record) }"
                          ></div>
                          <div class="st-record-card-body st-group-card-body">
                            <div class="st-group-card-top">
                              <strong class="st-record-card-title">
                                {{ getRecordTitle(preview.record) }}
                              </strong>
                            </div>
                            <div v-if="preview.fields.length" class="st-record-card-meta-list">
                              <div
                                v-for="field in preview.fields"
                                :key="field.id"
                                class="st-record-card-meta-row"
                              >
                                <span class="st-record-card-meta-label">
                                  {{ field.name }}
                                </span>
                                <span class="st-record-card-meta-value">
                                  {{
                                    getFieldDisplayValue(
                                      field,
                                      preview.record.data?.[field.fieldKey]
                                    )
                                  }}
                                </span>
                              </div>
                            </div>
                            <div v-else class="st-record-card-empty">暂无补充字段</div>
                            <div class="st-record-card-footer st-group-card-footer">
                              <span
                                v-if="preview.record.data?.field_date"
                                class="st-record-card-date"
                              >
                                {{ preview.record.data.field_date }}
                              </span>
                              <span v-else class="st-record-card-date st-record-card-date--muted">
                                未设置日期
                              </span>
                              <span class="st-record-card-action st-record-card-action--ghost">
                                查看记录
                              </span>
                            </div>
                          </div>
                        </article>
                      </div>
                    </section>
                    <div v-if="groupedRecords.length === 0" class="st-view-empty">
                      <div class="st-grid-empty-state st-grid-empty-state--compact">
                        <div class="st-grid-empty-icon">
                          <span class="icon-list text-lg"></span>
                        </div>
                        <div class="st-grid-empty-copy">
                          <p class="st-grid-empty-title">{{ groupedEmptyTitle }}</p>
                          <p class="st-grid-empty-desc">{{ groupedEmptyDescription }}</p>
                        </div>
                        <div v-if="groupedEmptyPills.length" class="st-grid-empty-pills">
                          <span
                            v-for="pill in groupedEmptyPills"
                            :key="pill"
                            class="st-grid-empty-pill"
                          >
                            {{ pill }}
                          </span>
                        </div>
                        <div class="st-grid-empty-actions">
                          <button
                            v-if="canManageCurrentTable"
                            type="button"
                            class="st-grid-empty-btn st-grid-empty-btn--primary"
                            @click="openRecordDialog()"
                          >
                            添加记录
                          </button>
                          <button
                            type="button"
                            class="st-grid-empty-btn"
                            @click="showGroupPanel = true"
                          >
                            调整分组
                          </button>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 统计视图 -->
              <div
                v-else-if="currentView?.viewType === 'statistics'"
                class="st-view-scene st-view-scene--statistics h-full overflow-hidden"
              >
                <div class="st-scene-head">
                  <div class="st-scene-copy">
                    <span class="st-scene-kicker">Insight Canvas</span>
                    <h3 class="st-scene-title">查看统计与趋势分布</h3>
                    <p class="st-scene-desc">{{ currentViewDescriptor.summary }}</p>
                  </div>
                  <div class="st-scene-meta">
                    <span class="st-scene-meta-pill">{{ filteredRecords.length }} 条样本</span>
                    <span class="st-scene-meta-pill">{{ normalizedFields.length }} 个字段</span>
                  </div>
                </div>
                <div class="st-scene-insight-grid">
                  <article
                    v-for="item in currentSceneHighlights"
                    :key="`statistics-${item.label}`"
                    class="st-scene-insight-card"
                  >
                    <span class="st-scene-insight-label">{{ item.label }}</span>
                    <strong class="st-scene-insight-value">{{ item.value }}</strong>
                    <p class="st-scene-insight-hint">{{ item.hint }}</p>
                  </article>
                </div>
                <section class="st-scene-strategy-strip">
                  <div class="st-scene-strategy-copy">
                    <span class="st-scene-strategy-kicker">Insight Recipe</span>
                    <div class="st-scene-strategy-title-row">
                      <h4 class="st-scene-strategy-title">{{ sceneStrategyTitle }}</h4>
                      <span class="st-scene-strategy-badge">{{ sceneStrategyBadge }}</span>
                    </div>
                    <p class="st-scene-strategy-desc">{{ sceneStrategyDescription }}</p>
                    <div class="st-scene-strategy-pills">
                      <span
                        v-for="pill in sceneStrategyPills"
                        :key="`statistics-${pill.label}`"
                        class="st-scene-strategy-pill"
                        :class="`st-scene-strategy-pill--${pill.tone}`"
                      >
                        {{ pill.label }}
                      </span>
                    </div>
                  </div>
                  <div class="st-scene-strategy-main">
                    <div class="st-scene-strategy-cards">
                      <article
                        v-for="card in sceneStrategyCards"
                        :key="`statistics-${card.label}`"
                        class="st-scene-strategy-card"
                      >
                        <span class="st-scene-strategy-card-label">{{ card.label }}</span>
                        <strong class="st-scene-strategy-card-value">{{ card.value }}</strong>
                        <span class="st-scene-strategy-card-hint">{{ card.hint }}</span>
                      </article>
                    </div>
                    <div class="st-scene-strategy-actions">
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFilterPanel = true"
                      >
                        筛选工作台
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showAiInsightPanel = true"
                      >
                        AI 洞察
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn st-scene-strategy-btn--primary"
                        @click="resetViewRecipe"
                      >
                        重置当前配方
                      </button>
                    </div>
                  </div>
                </section>
                <div class="st-scene-body st-scene-body--embed">
                  <StatisticsView :fields="tableData.fields" :records="tableData.records" />
                </div>
              </div>

              <!-- 日历视图 -->
              <div
                v-else-if="currentView?.viewType === 'calendar'"
                class="st-view-scene st-view-scene--calendar h-full overflow-hidden"
              >
                <div class="st-scene-head">
                  <div class="st-scene-copy">
                    <span class="st-scene-kicker">Schedule Canvas</span>
                    <h3 class="st-scene-title">围绕日期组织记录计划</h3>
                    <p class="st-scene-desc">{{ currentViewDescriptor.summary }}</p>
                  </div>
                  <div class="st-scene-meta">
                    <span class="st-scene-meta-pill">{{ dateFieldCount }} 个日期字段</span>
                    <span class="st-scene-meta-pill">{{ filteredRecords.length }} 条计划</span>
                  </div>
                </div>
                <div class="st-scene-insight-grid">
                  <article
                    v-for="item in currentSceneHighlights"
                    :key="`calendar-${item.label}`"
                    class="st-scene-insight-card"
                  >
                    <span class="st-scene-insight-label">{{ item.label }}</span>
                    <strong class="st-scene-insight-value">{{ item.value }}</strong>
                    <p class="st-scene-insight-hint">{{ item.hint }}</p>
                  </article>
                </div>
                <section class="st-scene-strategy-strip">
                  <div class="st-scene-strategy-copy">
                    <span class="st-scene-strategy-kicker">Calendar Recipe</span>
                    <div class="st-scene-strategy-title-row">
                      <h4 class="st-scene-strategy-title">{{ sceneStrategyTitle }}</h4>
                      <span class="st-scene-strategy-badge">{{ sceneStrategyBadge }}</span>
                    </div>
                    <p class="st-scene-strategy-desc">{{ sceneStrategyDescription }}</p>
                    <div class="st-scene-strategy-pills">
                      <span
                        v-for="pill in sceneStrategyPills"
                        :key="`calendar-${pill.label}`"
                        class="st-scene-strategy-pill"
                        :class="`st-scene-strategy-pill--${pill.tone}`"
                      >
                        {{ pill.label }}
                      </span>
                    </div>
                  </div>
                  <div class="st-scene-strategy-main">
                    <div class="st-scene-strategy-cards">
                      <article
                        v-for="card in sceneStrategyCards"
                        :key="`calendar-${card.label}`"
                        class="st-scene-strategy-card"
                      >
                        <span class="st-scene-strategy-card-label">{{ card.label }}</span>
                        <strong class="st-scene-strategy-card-value">{{ card.value }}</strong>
                        <span class="st-scene-strategy-card-hint">{{ card.hint }}</span>
                      </article>
                    </div>
                    <div class="st-scene-strategy-actions">
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFieldManager = true"
                      >
                        字段面板
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFilterPanel = true"
                      >
                        筛选工作台
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn st-scene-strategy-btn--primary"
                        @click="showAutomationPanel = true"
                      >
                        自动化
                      </button>
                    </div>
                  </div>
                </section>
                <div class="st-scene-body st-scene-body--embed">
                  <CalendarView
                    :fields="tableData.fields"
                    :records="tableData.records"
                    @expand-record="expandRecord"
                  />
                </div>
              </div>

              <!-- 仪表盘视图 -->
              <div
                v-else-if="currentView?.viewType === 'dashboard'"
                class="st-view-scene st-view-scene--statistics h-full overflow-hidden"
              >
                <div class="st-scene-head">
                  <div class="st-scene-copy">
                    <span class="st-scene-kicker">Dashboard Canvas</span>
                    <h3 class="st-scene-title">汇总多指标仪表盘</h3>
                    <p class="st-scene-desc">围绕关键图表和业务信号形成更直观的分析面板。</p>
                  </div>
                  <div class="st-scene-meta">
                    <span class="st-scene-meta-pill">{{ filteredRecords.length }} 条样本</span>
                    <span class="st-scene-meta-pill">{{ normalizedFields.length }} 个维度</span>
                  </div>
                </div>
                <div class="st-scene-insight-grid">
                  <article
                    v-for="item in currentSceneHighlights"
                    :key="`dashboard-${item.label}`"
                    class="st-scene-insight-card"
                  >
                    <span class="st-scene-insight-label">{{ item.label }}</span>
                    <strong class="st-scene-insight-value">{{ item.value }}</strong>
                    <p class="st-scene-insight-hint">{{ item.hint }}</p>
                  </article>
                </div>
                <section class="st-scene-strategy-strip">
                  <div class="st-scene-strategy-copy">
                    <span class="st-scene-strategy-kicker">Dashboard Recipe</span>
                    <div class="st-scene-strategy-title-row">
                      <h4 class="st-scene-strategy-title">{{ sceneStrategyTitle }}</h4>
                      <span class="st-scene-strategy-badge">{{ sceneStrategyBadge }}</span>
                    </div>
                    <p class="st-scene-strategy-desc">{{ sceneStrategyDescription }}</p>
                    <div class="st-scene-strategy-pills">
                      <span
                        v-for="pill in sceneStrategyPills"
                        :key="`dashboard-${pill.label}`"
                        class="st-scene-strategy-pill"
                        :class="`st-scene-strategy-pill--${pill.tone}`"
                      >
                        {{ pill.label }}
                      </span>
                    </div>
                  </div>
                  <div class="st-scene-strategy-main">
                    <div class="st-scene-strategy-cards">
                      <article
                        v-for="card in sceneStrategyCards"
                        :key="`dashboard-${card.label}`"
                        class="st-scene-strategy-card"
                      >
                        <span class="st-scene-strategy-card-label">{{ card.label }}</span>
                        <strong class="st-scene-strategy-card-value">{{ card.value }}</strong>
                        <span class="st-scene-strategy-card-hint">{{ card.hint }}</span>
                      </article>
                    </div>
                    <div class="st-scene-strategy-actions">
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showFilterPanel = true"
                      >
                        筛选工作台
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn"
                        @click="showAiInsightPanel = true"
                      >
                        AI 洞察
                      </button>
                      <button
                        type="button"
                        class="st-scene-strategy-btn st-scene-strategy-btn--primary"
                        @click="resetViewRecipe"
                      >
                        重置当前配方
                      </button>
                    </div>
                  </div>
                </section>
                <div class="st-scene-body st-scene-body--embed">
                  <DashboardBuilder :fields="tableData.fields" :records="tableData.records" />
                </div>
              </div>
            </div>

            <!-- 全局字段管理面板（覆盖整个系统视口） -->
            <Teleport to="body">
              <div
                v-if="showFieldManager"
                class="st-field-panel-backdrop"
                :class="{ 'st-field-panel-backdrop--mobile': isMobileWorkbench }"
                @click.self="showFieldManager = false"
              >
                <div
                  class="st-field-panel"
                  :class="{
                    'st-field-panel--mobile': isMobileWorkbench,
                    'st-field-panel--desktop': !isMobileWorkbench,
                  }"
                  role="dialog"
                  aria-modal="true"
                  aria-label="字段管理"
                  @click.stop
                >
                  <div class="st-field-panel-head">
                    <div class="st-field-panel-head-main">
                      <span class="st-panel-kicker">字段配置器</span>
                      <div class="st-panel-title-row">
                        <h3 class="st-panel-title">字段管理</h3>
                        <span class="st-panel-badge">{{ fieldPanelSummary.total }} 个字段</span>
                      </div>
                      <p class="st-panel-desc">
                        集中维护字段结构、宽度与选项配置，保持表格录入和展示语义一致。
                      </p>
                    </div>
                    <button
                      type="button"
                      class="st-panel-close"
                      aria-label="关闭字段管理面板"
                      @click="showFieldManager = false"
                    >
                      <span class="icon-close text-sm"></span>
                    </button>
                  </div>
                  <div class="st-field-panel-summary">
                    <div class="st-panel-metric-card">
                      <span class="st-panel-metric-label">主字段</span>
                      <strong class="st-panel-metric-value">
                        {{ fieldPanelSummary.primaryFieldName }}
                      </strong>
                      <span class="st-panel-metric-hint">默认用作记录标题展示</span>
                    </div>
                    <div class="st-panel-metric-card">
                      <span class="st-panel-metric-label">必填字段</span>
                      <strong class="st-panel-metric-value">
                        {{ fieldPanelSummary.requiredCount }}
                      </strong>
                      <span class="st-panel-metric-hint">
                        {{
                          fieldPanelSummary.requiredCount ? '用于关键数据约束' : '当前无强制录入项'
                        }}
                      </span>
                    </div>
                    <div class="st-panel-metric-card">
                      <span class="st-panel-metric-label">动态字段</span>
                      <strong class="st-panel-metric-value">
                        {{
                          fieldPanelSummary.selectFieldCount + fieldPanelSummary.formulaFieldCount
                        }}
                      </strong>
                      <span class="st-panel-metric-hint">
                        {{ fieldPanelSummary.selectFieldCount }} 个选项 /
                        {{ fieldPanelSummary.formulaFieldCount }} 个公式
                      </span>
                    </div>
                  </div>

                  <div class="st-field-panel-tools">
                    <label class="st-field-panel-search">
                      <svg class="st-field-panel-search-icon" viewBox="0 0 14 14" fill="none">
                        <circle cx="6" cy="6" r="4.5" stroke="currentColor" stroke-width="1.3" />
                        <path
                          d="M9.5 9.5L13 13"
                          stroke="currentColor"
                          stroke-width="1.3"
                          stroke-linecap="round"
                        />
                      </svg>
                      <input
                        v-model="fieldPanelSearch"
                        type="text"
                        class="st-field-panel-search-input"
                        placeholder="搜索字段名、类型或选项..."
                        aria-label="搜索字段"
                      />
                      <button
                        v-if="fieldPanelSearch"
                        type="button"
                        class="st-field-panel-search-clear"
                        aria-label="清空字段搜索"
                        @click="fieldPanelSearch = ''"
                      >
                        <span class="icon-close text-[10px]"></span>
                      </button>
                    </label>

                    <div class="st-field-panel-tools-meta">
                      <span class="st-field-panel-tools-pill">
                        {{ fieldPanelVisibleCount }} / {{ fieldPanelSummary.total }} 个字段
                      </span>
                      <span v-if="fieldPanelSearchKeyword" class="st-field-panel-tools-text">
                        当前为匹配结果
                      </span>
                    </div>
                    <div class="st-field-panel-state-rail">
                      <div class="st-field-panel-state-pills">
                        <span
                          v-for="pill in fieldPanelStatePills"
                          :key="pill.label"
                          class="st-field-panel-state-pill"
                          :class="`st-field-panel-state-pill--${pill.tone}`"
                        >
                          {{ pill.label }}
                        </span>
                      </div>
                      <div class="st-field-panel-state-actions">
                        <button
                          type="button"
                          class="st-field-panel-link-btn"
                          @click="showFilterPanel = true"
                        >
                          筛选规则
                        </button>
                        <button
                          type="button"
                          class="st-field-panel-link-btn"
                          @click="showSortPanel = true"
                        >
                          排序规则
                        </button>
                        <button
                          type="button"
                          class="st-field-panel-link-btn"
                          @click="showGroupPanel = true"
                        >
                          分组设置
                        </button>
                      </div>
                    </div>
                    <div class="st-field-panel-focus-card">
                      <div class="st-field-panel-focus-head">
                        <div class="st-field-panel-focus-copy">
                          <span class="st-field-panel-focus-kicker">
                            {{ focusedField ? '当前聚焦字段' : '字段协作建议' }}
                          </span>
                          <div class="st-field-panel-focus-title-row">
                            <strong class="st-field-panel-focus-title">
                              {{ focusedField ? focusedField.name : '先选择一个字段' }}
                            </strong>
                            <span
                              v-if="focusedField"
                              class="st-field-panel-focus-badge"
                              :class="{
                                'st-field-panel-focus-badge--active':
                                  getFieldSortDirection(focusedField.fieldKey) ||
                                  getFieldFilterOperator(focusedField.fieldKey) ||
                                  groupByField === focusedField.fieldKey,
                              }"
                            >
                              {{ getFieldTypeLabel(focusedField.fieldType) }}
                            </span>
                          </div>
                          <p class="st-field-panel-focus-desc">{{ fieldPanelFocusDescription }}</p>
                        </div>
                      </div>
                      <div class="st-field-panel-focus-pills">
                        <span
                          v-for="pill in fieldPanelFocusPills"
                          :key="pill.label"
                          class="st-field-panel-focus-pill"
                          :class="`st-field-panel-focus-pill--${pill.tone}`"
                        >
                          {{ pill.label }}
                        </span>
                      </div>
                      <div class="st-field-panel-focus-actions">
                        <button
                          v-if="focusedField"
                          type="button"
                          class="st-field-panel-focus-btn"
                          @click="toggleQuickFieldSort(focusedField.fieldKey, 'asc')"
                        >
                          升序聚焦
                        </button>
                        <button
                          v-if="focusedField"
                          type="button"
                          class="st-field-panel-focus-btn"
                          @click="toggleQuickFieldPresenceFilter(focusedField.fieldKey)"
                        >
                          {{
                            getFieldFilterOperator(focusedField.fieldKey) ? '取消筛选' : '仅看非空'
                          }}
                        </button>
                        <button
                          v-if="focusedField"
                          type="button"
                          class="st-field-panel-focus-btn st-field-panel-focus-btn--primary"
                          @click="openFieldManagerFor(focusedField)"
                        >
                          打开字段定位
                        </button>
                        <button
                          v-else
                          type="button"
                          class="st-field-panel-focus-btn st-field-panel-focus-btn--primary"
                          @click="showFieldManager = true"
                        >
                          浏览字段结构
                        </button>
                      </div>
                    </div>
                  </div>

                  <div class="st-field-panel-list">
                    <section
                      v-for="section in groupedFieldSections"
                      :key="section.key"
                      class="st-field-section"
                    >
                      <button
                        type="button"
                        class="st-field-section-head"
                        :aria-expanded="isFieldSectionCollapsed(section.key) ? 'false' : 'true'"
                        @click="toggleFieldSection(section.key)"
                      >
                        <div class="st-field-section-copy">
                          <div class="st-field-section-title-row">
                            <h4 class="st-field-section-title">{{ section.title }}</h4>
                          </div>
                          <p class="st-field-section-desc">{{ section.description }}</p>
                        </div>
                        <div class="st-field-section-actions">
                          <span class="st-field-section-badge">
                            {{ section.fields.length }} 个字段
                          </span>
                          <span
                            class="st-field-section-chevron"
                            :class="{
                              'st-field-section-chevron--collapsed': isFieldSectionCollapsed(
                                section.key
                              ),
                            }"
                          >
                            <svg width="12" height="12" viewBox="0 0 12 12" fill="none">
                              <path
                                d="M3 4.5L6 7.5L9 4.5"
                                stroke="currentColor"
                                stroke-width="1.4"
                                stroke-linecap="round"
                                stroke-linejoin="round"
                              />
                            </svg>
                          </span>
                        </div>
                      </button>

                      <div
                        v-if="!isFieldSectionCollapsed(section.key)"
                        class="st-field-section-list"
                      >
                        <div
                          v-for="field in section.fields"
                          :key="field.id"
                          class="st-field-card group"
                          :class="{ 'st-field-card--active': focusedFieldId === field.id }"
                          :data-field-id="field.id"
                        >
                          <div class="st-field-card-head">
                            <div class="st-field-card-title-wrap">
                              <span class="icon-drag st-field-card-drag"></span>
                              <span
                                :class="getFieldIcon(field.fieldType)"
                                class="st-field-card-icon"
                              ></span>
                              <div class="min-w-0 flex-1">
                                <div class="st-field-card-title">
                                  <span class="truncate">{{ field.name }}</span>
                                  <span v-if="field.required" class="st-field-card-required">
                                    必填
                                  </span>
                                </div>
                                <div class="st-field-card-meta">
                                  <span>{{ getFieldTypeLabel(field.fieldType) }}</span>
                                  <span>宽度 {{ field.width || 150 }}</span>
                                  <span v-if="field.options?.options?.length">
                                    {{ field.options.options.length }} 个选项
                                  </span>
                                  <span
                                    v-if="getFieldSortDirection(field.fieldKey)"
                                    class="st-field-card-state-pill st-field-card-state-pill--sort"
                                  >
                                    {{
                                      getFieldSortDirection(field.fieldKey) === 'asc'
                                        ? '升序中'
                                        : '降序中'
                                    }}
                                  </span>
                                  <span
                                    v-if="getFieldFilterOperator(field.fieldKey)"
                                    class="st-field-card-state-pill st-field-card-state-pill--filter"
                                  >
                                    {{ getFieldFilterLabel(field.fieldKey) }}
                                  </span>
                                  <span
                                    v-if="groupByField === field.fieldKey"
                                    class="st-field-card-state-pill st-field-card-state-pill--group"
                                  >
                                    分组中
                                  </span>
                                </div>
                              </div>
                            </div>

                            <div class="st-field-card-actions">
                              <button
                                type="button"
                                class="st-field-card-action"
                                :aria-label="'重命名字段 ' + field.name"
                                @click="startRenameField(field)"
                              >
                                <span class="icon-edit text-xs"></span>
                              </button>
                              <button
                                type="button"
                                class="st-field-card-action"
                                :aria-label="'编辑字段 ' + field.name"
                                @click="startEditField(field)"
                              >
                                <span class="icon-edit text-xs"></span>
                              </button>
                              <button
                                type="button"
                                class="st-field-card-action st-field-card-action--danger"
                                :aria-label="'删除字段 ' + field.name"
                                @click="handleDeleteField(field)"
                              >
                                <span class="icon-delete text-xs"></span>
                              </button>
                            </div>
                          </div>
                          <div class="st-field-card-quickbar">
                            <button
                              type="button"
                              class="st-field-card-chip"
                              :class="{
                                'st-field-card-chip--active':
                                  getFieldSortDirection(field.fieldKey) === 'asc',
                              }"
                              @click="toggleQuickFieldSort(field.fieldKey, 'asc')"
                            >
                              升序
                            </button>
                            <button
                              type="button"
                              class="st-field-card-chip"
                              :class="{
                                'st-field-card-chip--active':
                                  getFieldSortDirection(field.fieldKey) === 'desc',
                              }"
                              @click="toggleQuickFieldSort(field.fieldKey, 'desc')"
                            >
                              降序
                            </button>
                            <button
                              type="button"
                              class="st-field-card-chip"
                              :class="{
                                'st-field-card-chip--filter': Boolean(
                                  getFieldFilterOperator(field.fieldKey)
                                ),
                              }"
                              @click="toggleQuickFieldPresenceFilter(field.fieldKey)"
                            >
                              {{
                                getFieldFilterOperator(field.fieldKey)
                                  ? getFieldFilterLabel(field.fieldKey)
                                  : '非空筛选'
                              }}
                            </button>
                            <button
                              v-if="
                                getFieldSortDirection(field.fieldKey) ||
                                getFieldFilterOperator(field.fieldKey)
                              "
                              type="button"
                              class="st-field-card-chip st-field-card-chip--clear"
                              @click="clearQuickFieldState(field.fieldKey)"
                            >
                              清除
                            </button>
                          </div>
                        </div>
                      </div>
                    </section>

                    <div v-if="groupedFieldSections.length === 0" class="st-field-panel-empty">
                      <span class="st-field-panel-empty-icon icon-search"></span>
                      <div class="st-field-panel-empty-copy">
                        <strong class="st-field-panel-empty-title">没有匹配的字段</strong>
                        <p class="st-field-panel-empty-desc">
                          可以换个关键词，或者直接清空搜索查看完整字段结构。
                        </p>
                      </div>
                      <button
                        type="button"
                        class="st-config-secondary-btn"
                        @click="fieldPanelSearch = ''"
                      >
                        清空搜索
                      </button>
                    </div>
                  </div>
                  <div class="st-field-panel-foot">
                    <button
                      type="button"
                      class="st-panel-primary-btn"
                      @click="showAddFieldDialog = true"
                    >
                      <span class="icon-add text-sm"></span>
                      添加字段
                    </button>
                  </div>
                </div>
              </div>
            </Teleport>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <div v-else class="st-empty-state">
        <div class="st-empty-state-inner">
          <!-- 装饰性光晕 -->
          <div class="st-empty-icon-wrap">
            <div class="st-empty-halo"></div>
            <div class="st-empty-icon-box">
              <span class="icon-table st-empty-icon"></span>
            </div>
          </div>
          <div class="st-empty-badges">
            <span class="st-empty-badge st-empty-badge--indigo">Airtable 风格工作台</span>
            <span class="st-empty-badge st-empty-badge--sky">多视图</span>
            <span class="st-empty-badge st-empty-badge--emerald">字段工作台</span>
          </div>
          <h3 class="st-empty-title">先创建一张可工作的表</h3>
          <p class="st-empty-desc">
            Smart Table
            会帮你把项目、任务、客户或流程台账整理成统一工作区；创建后会自动记住你上次打开的表格和视图，下次可以从上次进度继续。
          </p>
          <div class="st-empty-feature-grid">
            <div class="st-empty-feature-card">
              <div class="st-empty-feature-head">
                <span class="st-empty-feature-icon st-empty-feature-icon--emerald">
                  <span class="icon-tick st-empty-feature-icon-inner"></span>
                </span>
                <strong class="st-empty-feature-label">字段系统</strong>
              </div>
              <p class="st-empty-feature-desc">
                文本、数字、单选、多选、日期、评分等字段都能直接组合成业务结构。
              </p>
            </div>
            <div class="st-empty-feature-card">
              <div class="st-empty-feature-head">
                <span class="st-empty-feature-icon st-empty-feature-icon--sky">
                  <span class="icon-kanban st-empty-feature-icon-inner"></span>
                </span>
                <strong class="st-empty-feature-label">多视图切换</strong>
              </div>
              <p class="st-empty-feature-desc">
                表格、看板、画廊、表单和统计视图可以围绕同一份数据协同工作。
              </p>
            </div>
            <div class="st-empty-feature-card">
              <div class="st-empty-feature-head">
                <span class="st-empty-feature-icon st-empty-feature-icon--amber">
                  <span class="icon-filter st-empty-feature-icon-inner"></span>
                </span>
                <strong class="st-empty-feature-label">视图操作</strong>
              </div>
              <p class="st-empty-feature-desc">
                筛选、排序、字段配置和批量操作让这张表更像一个持续工作的控制台。
              </p>
            </div>
          </div>
          <div class="st-empty-actions">
            <button
              class="st-empty-btn-primary"
              data-tour="smart-table-create"
              @click="showCreateDialog = true"
            >
              <span class="icon-add text-sm"></span>
              新建第一张表
            </button>
            <button type="button" class="st-empty-btn-secondary" @click="openSmartTableOnboarding">
              <span class="icon-lightbulb text-sm"></span>
              看一下新手提示
            </button>
            <span class="st-empty-btn-hint">
              <span class="icon-lightbulb text-sm"></span>
              建议先创建字段，再配置视图
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 对话框/面板 ========== -->

    <Teleport to="body">
      <div
        v-if="showMobileTablePanel"
        class="st-mobile-sidebar-backdrop"
        @click.self="closeMobileTablePanel"
      >
        <div class="st-mobile-sidebar-shell" @click.stop>
          <SmartTableSidebar
            :tables="tables"
            :current-table-id="currentTableId"
            :loading="listLoading"
            :mobile-mode="true"
            :mobile-visible="showMobileTablePanel"
            @create-table="openCreateTableFromMobile"
            @select-table="handleMobileTableSelect"
            @close-mobile="closeMobileTablePanel"
            @toggle-collapse="closeMobileTablePanel"
            @table-context-menu="openTableContextMenu"
          />
        </div>
      </div>
    </Teleport>

    <!-- 记录展开详情抽屉 -->
    <Teleport to="body">
      <Transition name="st-drawer">
        <div v-if="expandedRecord" class="st-drawer-backdrop" @click.self="expandedRecord = null">
          <div class="st-drawer" :style="{ '--st-record-accent': expandedRecordAccentColor }">
            <div class="st-drawer-header">
              <div class="st-drawer-head-main">
                <div class="st-drawer-head-topline">
                  <span class="st-panel-kicker">记录工作台</span>
                  <span
                    class="st-drawer-head-accent"
                    :style="{ background: expandedRecordAccentColor }"
                  ></span>
                </div>
                <div class="st-panel-title-row">
                  <h3 class="st-panel-title st-panel-title--drawer">
                    {{ getRecordTitle(expandedRecord) || '记录详情' }}
                  </h3>
                  <span
                    class="st-panel-badge"
                    :class="!canManageCurrentTable ? 'st-panel-badge--viewer' : ''"
                  >
                    {{ canManageCurrentTable ? '可编辑' : '只读' }}
                  </span>
                </div>
                <p class="st-panel-desc">
                  按字段结构查看当前记录的完整内容，并在需要时切换到编辑模式。
                </p>
                <div v-if="expandedRecordMetaItems.length" class="st-drawer-meta">
                  <span
                    v-for="item in expandedRecordMetaItems"
                    :key="item"
                    class="st-drawer-meta-pill"
                  >
                    {{ item }}
                  </span>
                </div>
              </div>
              <div class="st-drawer-actions">
                <button
                  v-if="canManageCurrentTable"
                  type="button"
                  class="st-drawer-btn st-drawer-btn--primary"
                  @click="openExpandedRecordEditor"
                >
                  <svg width="15" height="15" viewBox="0 0 15 15" fill="none">
                    <path
                      d="M10.5 2.5l2 2M4 9l-1 3 3-1 7-7-2-2-7 7z"
                      stroke="currentColor"
                      stroke-width="1.2"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                  </svg>
                  <span>编辑记录</span>
                </button>
                <button
                  type="button"
                  class="st-drawer-btn st-drawer-btn--soft"
                  @click="expandedRecord = null"
                >
                  <svg width="15" height="15" viewBox="0 0 15 15" fill="none">
                    <path
                      d="M4 4l7 7M11 4l-7 7"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linecap="round"
                    />
                  </svg>
                  <span>关闭</span>
                </button>
              </div>
            </div>
            <div class="st-drawer-body">
              <div class="st-drawer-summary-shell">
                <div class="st-drawer-spotlight">
                  <div class="st-drawer-spotlight-head">
                    <span class="st-drawer-spotlight-kicker">记录概览</span>
                    <span class="st-drawer-spotlight-badge">
                      完整度 {{ expandedRecordCompletionPercent }}%
                    </span>
                  </div>
                  <strong class="st-drawer-spotlight-title">
                    {{ expandedRecordSpotlightTitle }}
                  </strong>
                  <p class="st-drawer-spotlight-desc">
                    {{ expandedRecordSpotlightDescription }}
                  </p>
                  <div v-if="expandedRecordContextPills.length" class="st-drawer-context-pills">
                    <span
                      v-for="pill in expandedRecordContextPills"
                      :key="pill.label"
                      class="st-drawer-context-pill"
                      :class="`st-drawer-context-pill--${pill.tone}`"
                    >
                      {{ pill.label }}
                    </span>
                  </div>
                  <div class="st-drawer-progress">
                    <div class="st-drawer-progress-copy">
                      <span class="st-drawer-progress-label">字段完成度</span>
                      <span class="st-drawer-progress-value">
                        {{ expandedRecordFilledFieldCount }}/{{ normalizedFields.length }}
                      </span>
                    </div>
                    <div class="st-drawer-progress-track">
                      <span
                        class="st-drawer-progress-bar"
                        :style="{ width: `${expandedRecordCompletionPercent}%` }"
                      ></span>
                    </div>
                  </div>
                </div>
                <div class="st-drawer-summary">
                  <div
                    v-for="metric in expandedRecordSummaryMetrics"
                    :key="metric.label"
                    class="st-panel-metric-card"
                  >
                    <span class="st-panel-metric-label">{{ metric.label }}</span>
                    <strong class="st-panel-metric-value">{{ metric.value }}</strong>
                    <span class="st-panel-metric-hint">{{ metric.hint }}</span>
                  </div>
                </div>
              </div>
              <div class="st-drawer-sections">
                <section
                  v-for="section in expandedRecordSections"
                  :key="section.key"
                  class="st-drawer-section"
                >
                  <div class="st-drawer-section-head">
                    <div class="st-drawer-section-copy">
                      <span class="st-drawer-section-kicker">{{ section.title }}</span>
                      <p class="st-drawer-section-desc">{{ section.description }}</p>
                    </div>
                    <span class="st-drawer-section-badge">{{ section.fields.length }} 项</span>
                  </div>
                  <div class="st-drawer-field-list">
                    <div
                      v-for="field in section.fields"
                      :key="field.id"
                      class="st-drawer-field"
                      :class="{
                        'st-drawer-field--empty': !isRecordFieldFilled(
                          expandedRecord?.data?.[field.fieldKey]
                        ),
                      }"
                    >
                      <div class="st-drawer-field-label">
                        <div class="st-drawer-field-title-row">
                          <span
                            :class="getFieldIcon(field.fieldType)"
                            class="st-drawer-field-icon"
                          ></span>
                          <span>{{ field.name }}</span>
                        </div>
                        <div class="st-drawer-field-meta">
                          <span class="st-drawer-field-meta-pill">
                            {{ getFieldTypeLabel(field.fieldType) }}
                          </span>
                          <span
                            v-if="field.required"
                            class="st-drawer-field-meta-pill st-drawer-field-meta-pill--warn"
                          >
                            必填
                          </span>
                          <span
                            class="st-drawer-field-meta-pill"
                            :class="
                              isRecordFieldFilled(expandedRecord?.data?.[field.fieldKey])
                                ? 'st-drawer-field-meta-pill--active'
                                : 'st-drawer-field-meta-pill--muted'
                            "
                          >
                            {{
                              isRecordFieldFilled(expandedRecord?.data?.[field.fieldKey])
                                ? '已填写'
                                : '待补充'
                            }}
                          </span>
                        </div>
                      </div>
                      <div
                        class="st-drawer-field-value"
                        :class="{
                          'st-drawer-field-value--empty': !isRecordFieldFilled(
                            expandedRecord?.data?.[field.fieldKey]
                          ),
                        }"
                      >
                        <template
                          v-if="isRecordFieldFilled(expandedRecord?.data?.[field.fieldKey])"
                        >
                          <CellRenderer
                            :field="field"
                            :value="expandedRecord.data?.[field.fieldKey]"
                          />
                        </template>
                        <span v-else class="st-drawer-empty-value">暂无内容，可后续补充</span>
                      </div>
                    </div>
                  </div>
                </section>
              </div>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>

    <CreateTableDialog
      v-model="showCreateDialog"
      @submit="handleCreateTable"
      @submit-template="handleCreateFromTemplate"
    />
    <AddFieldDialog
      v-model="showAddFieldDialog"
      :fields="tableData?.fields || []"
      @submit="handleAddField"
    />
    <RecordDialog
      v-model="showRecordDialog"
      :record="editingRecord"
      :fields="tableData?.fields || []"
      :readonly="!canManageCurrentTable"
      @submit="handleSaveRecord"
    />
    <FilterPanel
      v-model="showFilterPanel"
      :fields="tableData?.fields || []"
      :initial-filters="activeFilters"
      @apply="applyFilters"
    />
    <SortPanel
      v-model="showSortPanel"
      :fields="tableData?.fields || []"
      :initial-sorts="activeSorts"
      @apply="applySorts"
    />
    <GroupPanel
      v-model="showGroupPanel"
      :fields="tableData?.fields || []"
      :selected-field="groupByField"
      @apply="setGroupBy"
    />
    <ConditionalFormatPanel
      v-model="showCondFormatPanel"
      :fields="tableData?.fields || []"
      :rules="conditionalFormats"
      @apply="handleConditionalFormatsApply"
    />

    <!-- 颜色选择器 -->
    <Teleport to="body">
      <div v-if="showColorPicker" class="fixed inset-0 z-[99]" @click="showColorPicker = false">
        <div
          class="st-color-picker-popup"
          :style="{ left: colorPickerPos.x + 'px', top: colorPickerPos.y + 'px' }"
          @click.stop
        >
          <div class="st-color-picker-label">记录填色</div>
          <div class="st-color-picker-grid">
            <button
              v-for="c in recordColors"
              :key="c.value"
              type="button"
              class="st-color-picker-swatch"
              :class="c.class"
              :aria-label="'设置颜色 ' + c.name"
              :title="c.name"
              @click="applyRecordColor(c.value)"
            ></button>
          </div>
          <button class="st-color-picker-clear" @click="applyRecordColor(null)">清除颜色</button>
        </div>
      </div>
    </Teleport>

    <!-- 编辑字段对话框 -->
    <div
      v-if="showEditFieldDialog"
      class="st-config-modal-backdrop"
      @click.self="showEditFieldDialog = false"
    >
      <div class="st-config-modal">
        <div class="st-config-modal-head">
          <div class="st-config-modal-head-main">
            <span class="st-panel-kicker">字段配置器</span>
            <div class="st-panel-title-row">
              <h3 class="st-panel-title">编辑字段</h3>
              <span class="st-panel-badge">
                {{ getFieldTypeLabel(editFieldForm.fieldType) }}
              </span>
            </div>
            <p class="st-panel-desc">
              调整字段名称、类型、宽度和选项配置，统一工作台中的字段展示与录入体验。
            </p>
          </div>
          <button
            type="button"
            class="st-panel-close"
            aria-label="关闭编辑字段对话框"
            @click="showEditFieldDialog = false"
          >
            <span class="icon-close text-xl"></span>
          </button>
        </div>
        <div class="st-config-modal-body">
          <div class="st-config-form">
            <div class="st-config-section">
              <label class="st-config-label">字段名称</label>
              <p class="st-config-hint">名称会直接影响列表头部、记录表单和详情展示。</p>
              <input v-model="editFieldForm.name" type="text" class="st-config-input" />
            </div>
            <div class="st-config-section">
              <label class="st-config-label">字段类型</label>
              <p class="st-config-hint">类型决定单元格编辑方式和记录表单的输入控件。</p>
              <select v-model="editFieldForm.fieldType" class="st-config-input">
                <optgroup label="文本">
                  <option value="text">单行文本</option>
                  <option value="textarea">多行文本</option>
                  <option value="url">链接</option>
                  <option value="email">邮箱</option>
                  <option value="phone">电话</option>
                </optgroup>
                <optgroup label="数字">
                  <option value="number">数字</option>
                  <option value="currency">货币</option>
                  <option value="percent">百分比</option>
                </optgroup>
                <optgroup label="选择">
                  <option value="select">单选</option>
                  <option value="multi_select">多选</option>
                  <option value="checkbox">复选框</option>
                </optgroup>
                <optgroup label="日期">
                  <option value="date">日期</option>
                  <option value="datetime">日期时间</option>
                </optgroup>
                <optgroup label="其他">
                  <option value="rating">评分</option>
                  <option value="progress">进度</option>
                  <option value="formula">公式</option>
                </optgroup>
              </select>
            </div>
            <div
              v-if="
                editFieldForm.fieldType === 'select' || editFieldForm.fieldType === 'multi_select'
              "
              class="st-config-section"
            >
              <div class="st-config-section-head">
                <div>
                  <label class="st-config-label">选项配置</label>
                  <p class="st-config-hint">为选项字段定义统一的可选值和标识颜色。</p>
                </div>
                <button
                  type="button"
                  class="st-config-secondary-btn"
                  @click="editFieldForm.options.push({ name: '', color: '#8F959E' })"
                >
                  添加选项
                </button>
              </div>
              <div class="st-config-option-list">
                <div
                  v-for="(option, index) in editFieldForm.options"
                  :key="index"
                  class="st-config-option-row"
                >
                  <input
                    v-model="option.name"
                    type="text"
                    placeholder="选项名称"
                    class="st-config-input"
                  />
                  <input v-model="option.color" type="color" class="st-config-color-input" />
                  <button
                    type="button"
                    class="st-field-card-action st-field-card-action--danger"
                    aria-label="删除选项"
                    @click="editFieldForm.options.splice(index, 1)"
                  >
                    <span class="icon-delete"></span>
                  </button>
                </div>
              </div>
            </div>
            <div class="st-config-section">
              <label class="st-config-label">宽度</label>
              <p class="st-config-hint">控制表格视图下的列宽，兼顾信息密度与可读性。</p>
              <input
                v-model.number="editFieldForm.width"
                type="number"
                min="80"
                max="500"
                class="st-config-input"
              />
            </div>
          </div>

          <aside class="st-config-aside">
            <div class="st-panel-metric-card">
              <span class="st-panel-metric-label">当前类型</span>
              <strong class="st-panel-metric-value">
                {{ getFieldTypeLabel(editFieldForm.fieldType) }}
              </strong>
              <span class="st-panel-metric-hint">影响录入组件与单元格表现</span>
            </div>
            <div class="st-panel-metric-card">
              <span class="st-panel-metric-label">列宽建议</span>
              <strong class="st-panel-metric-value">{{ editFieldForm.width || 150 }}</strong>
              <span class="st-panel-metric-hint">推荐在 120 - 240 之间保持最佳密度</span>
            </div>
            <div class="st-panel-metric-card">
              <span class="st-panel-metric-label">预览标签</span>
              <div class="st-config-preview-tags">
                <span class="st-config-preview-tag">{{ editFieldForm.name || '未命名字段' }}</span>
                <span
                  v-if="editFieldForm.options?.length"
                  class="st-config-preview-tag st-config-preview-tag--soft"
                >
                  {{ editFieldForm.options.length }} 个选项
                </span>
              </div>
              <span class="st-panel-metric-hint">用于快速检查字段命名与配置是否清晰</span>
            </div>
          </aside>
        </div>
        <div class="st-config-modal-foot">
          <button
            type="button"
            class="st-config-secondary-btn"
            @click="showEditFieldDialog = false"
          >
            取消
          </button>
          <button type="button" class="st-panel-primary-btn" @click="saveEditField">
            保存字段
          </button>
        </div>
      </div>
    </div>

    <!-- 视图配置 -->
    <div
      v-if="showCardPreviewConfig"
      class="st-config-modal-backdrop"
      @click.self="showCardPreviewConfig = false"
    >
      <div class="st-config-modal">
        <div class="st-config-modal-head">
          <div class="st-config-modal-head-main">
            <span class="st-panel-kicker">View Setup</span>
            <div class="st-panel-title-row">
              <h3 class="st-panel-title">配置当前视图</h3>
              <span class="st-panel-badge">{{ currentViewDescriptor.label }}</span>
            </div>
            <p class="st-panel-desc">
              围绕当前视图统一管理卡片预览与分组结构，让场景配置不再分散在多个入口里。
            </p>
          </div>
          <button
            type="button"
            class="st-panel-close"
            aria-label="关闭视图配置"
            @click="showCardPreviewConfig = false"
          >
            <span class="icon-close text-xl"></span>
          </button>
        </div>
        <div class="st-config-modal-body">
          <div class="st-config-form">
            <div v-if="currentViewSupportsConfigurableGrouping" class="st-config-section">
              <div class="st-config-section-topline">
                <span class="st-config-section-kicker">分组映射</span>
                <span class="st-config-section-status">下拉选择</span>
              </div>
              <label class="st-config-label">{{ currentViewGroupFieldLabel }}</label>
              <p class="st-config-hint">
                {{ currentViewGroupFieldHint }}
              </p>
              <div class="st-config-select-shell">
                <select
                  v-model="cardPreviewConfigForm.groupBy"
                  class="st-config-input st-config-input--select"
                >
                  <option
                    v-for="field in currentViewGroupableFields"
                    :key="field.id"
                    :value="field.fieldKey"
                  >
                    {{ field.name }} · {{ getFieldTypeLabel(field.fieldType) }}
                  </option>
                </select>
                <span class="st-config-select-icon" aria-hidden="true">
                  <svg viewBox="0 0 16 16" fill="none">
                    <path
                      d="M4 6.5L8 10L12 6.5"
                      stroke="currentColor"
                      stroke-width="1.6"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                  </svg>
                </span>
              </div>
            </div>
            <div class="st-config-section">
              <div class="st-config-section-topline">
                <span class="st-config-section-kicker">预览密度</span>
                <span class="st-config-section-status">
                  {{ cardPreviewConfigForm.limit }} 个字段
                </span>
              </div>
              <label class="st-config-label">预览字段数量</label>
              <p class="st-config-hint">
                决定每张卡片最多展示多少个辅助字段，推荐保持在 2 到 4 个之间。
              </p>
              <div class="st-preview-limit-grid">
                <button
                  v-for="limit in [1, 2, 3, 4, 5]"
                  :key="limit"
                  type="button"
                  class="st-preview-limit-chip"
                  :class="{
                    'st-preview-limit-chip--active': cardPreviewConfigForm.limit === limit,
                  }"
                  @click="cardPreviewConfigForm.limit = limit"
                >
                  {{ limit }} 个
                </button>
              </div>
            </div>
            <div class="st-config-section">
              <div class="st-config-section-topline">
                <span class="st-config-section-kicker">预览字段</span>
                <span class="st-config-section-status">
                  {{
                    cardPreviewConfigForm.fieldKeys.length
                      ? `已固定 ${cardPreviewConfigForm.fieldKeys.length} 项`
                      : '自动补全'
                  }}
                </span>
              </div>
              <div class="st-config-section-head">
                <div>
                  <label class="st-config-label">固定预览字段</label>
                  <p class="st-config-hint">
                    不选择时采用自动模式；选择后会优先按这里的字段顺序展示。
                  </p>
                  <p
                    v-if="currentViewSupportsConfigurableGrouping && currentViewSelectedGroupField"
                    class="st-config-hint"
                  >
                    当前 {{ currentViewGroupFieldLabel }}“{{
                      currentViewSelectedGroupField.name
                    }}”会自动从卡片预览中排除。
                  </p>
                </div>
                <button
                  type="button"
                  class="st-config-secondary-btn"
                  @click="resetCardPreviewFieldSelection"
                >
                  切回自动模式
                </button>
              </div>
              <div class="st-preview-field-grid">
                <button
                  v-for="field in cardPreviewSelectableFields"
                  :key="field.id"
                  type="button"
                  class="st-preview-field-option"
                  :class="{
                    'st-preview-field-option--active': cardPreviewConfigForm.fieldKeys.includes(
                      field.fieldKey
                    ),
                  }"
                  @click="toggleCardPreviewField(field.fieldKey)"
                >
                  <span class="st-preview-field-name">{{ field.name }}</span>
                  <span class="st-preview-field-meta">
                    {{ getFieldTypeLabel(field.fieldType) }}
                  </span>
                </button>
              </div>
            </div>
          </div>

          <aside class="st-config-aside">
            <div v-if="currentViewSupportsConfigurableGrouping" class="st-panel-metric-card">
              <span class="st-panel-metric-label">{{ currentViewGroupFieldLabel }}</span>
              <strong class="st-panel-metric-value">
                {{ currentViewSelectedGroupField?.name || '未设置' }}
              </strong>
              <span class="st-panel-metric-hint">
                {{ currentViewGroupFieldMetricHint }}
              </span>
            </div>
            <div class="st-panel-metric-card">
              <span class="st-panel-metric-label">当前模式</span>
              <strong class="st-panel-metric-value">
                {{ cardPreviewConfigForm.fieldKeys.length ? '固定字段' : '自动预览' }}
              </strong>
              <span class="st-panel-metric-hint">
                {{
                  cardPreviewConfigForm.fieldKeys.length
                    ? '卡片会优先按所选字段展示'
                    : '卡片会按记录内容动态挑选可读字段'
                }}
              </span>
            </div>
            <div class="st-panel-metric-card">
              <span class="st-panel-metric-label">预览上限</span>
              <strong class="st-panel-metric-value">{{ cardPreviewConfigForm.limit }}</strong>
              <span class="st-panel-metric-hint">
                每张卡片最多展示 {{ cardPreviewConfigForm.limit }} 个字段
              </span>
            </div>
            <div class="st-panel-metric-card">
              <span class="st-panel-metric-label">当前选择</span>
              <div class="st-config-preview-tags">
                <span
                  v-for="field in cardPreviewConfigSelectedFields"
                  :key="field.fieldKey"
                  class="st-config-preview-tag"
                >
                  {{ field.name }}
                </span>
                <span
                  v-if="!cardPreviewConfigSelectedFields.length"
                  class="st-config-preview-tag st-config-preview-tag--soft"
                >
                  自动补全
                </span>
              </div>
              <span class="st-panel-metric-hint">
                {{ cardPreviewConfigSummary }}
              </span>
            </div>
          </aside>
        </div>
        <div class="st-config-modal-foot">
          <button
            type="button"
            class="st-config-secondary-btn"
            @click="showCardPreviewConfig = false"
          >
            取消
          </button>
          <button
            type="button"
            class="st-panel-primary-btn"
            :disabled="savingCardPreviewConfig"
            @click="saveCardPreviewConfig"
          >
            {{ savingCardPreviewConfig ? '保存中...' : '保存配置' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 编辑表格对话框 -->
    <div
      v-if="showEditTableDialog"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black bg-opacity-50"
      @click.self="showEditTableDialog = false"
    >
      <div class="st-dialog-panel st-dialog-panel--md">
        <div class="st-dialog-head">
          <h3 class="st-dialog-title">编辑表格</h3>
          <button
            type="button"
            class="st-dialog-close"
            aria-label="关闭编辑表格对话框"
            @click="showEditTableDialog = false"
          >
            <span class="icon-close text-xl"></span>
          </button>
        </div>
        <div class="st-dialog-body">
          <div class="st-form-field">
            <label class="st-form-label">表格名称</label>
            <input v-model="editTableForm.name" type="text" class="st-input" />
          </div>
          <div class="st-form-field">
            <label class="st-form-label">描述</label>
            <textarea v-model="editTableForm.description" rows="3" class="st-input"></textarea>
          </div>
        </div>
        <div class="st-dialog-foot">
          <button class="st-btn st-btn--ghost" @click="showEditTableDialog = false">取消</button>
          <button class="st-btn st-btn--primary" @click="saveEditTable">保存</button>
        </div>
      </div>
    </div>

    <div
      v-if="showShareDialog"
      class="fixed inset-0 z-[120] flex items-center justify-center bg-black/50 px-4"
      @click.self="showShareDialog = false"
    >
      <div class="w-full max-w-3xl rounded-2xl bg-white shadow-2xl dark:bg-slate-900">
        <div
          class="flex items-center justify-between border-b border-slate-200 px-6 py-4 dark:border-slate-800"
        >
          <div>
            <h3 class="text-lg font-semibold text-slate-900 dark:text-slate-100">共享成员</h3>
            <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">
              默认仅创建人可见，可邀请已注册账号加入只读查看。
            </p>
          </div>
          <button
            class="text-slate-400 transition hover:text-slate-600 dark:hover:text-slate-200"
            @click="showShareDialog = false"
          >
            <span class="icon-close text-lg"></span>
          </button>
        </div>

        <div class="grid gap-6 px-6 py-5 lg:grid-cols-[1.1fr,0.9fr]">
          <div class="space-y-4">
            <div>
              <div class="mb-2 text-sm font-medium text-slate-800 dark:text-slate-100">
                邀请成员
              </div>
              <div class="flex gap-2">
                <input
                  v-model="inviteKeyword"
                  type="text"
                  class="flex-1 rounded-lg border border-slate-200 px-3 py-2 text-sm outline-none transition focus:border-brandColor dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100"
                  placeholder="搜索用户名 / 昵称 / 邮箱"
                  @keyup.enter="loadInviteCandidates"
                />
                <button
                  class="rounded-lg bg-brandColor px-4 py-2 text-sm font-medium text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
                  :disabled="inviteLoading"
                  @click="loadInviteCandidates"
                >
                  {{ inviteLoading ? '搜索中...' : '搜索' }}
                </button>
              </div>
            </div>

            <div class="rounded-xl border border-slate-200 dark:border-slate-800">
              <div
                class="border-b border-slate-200 px-4 py-3 text-sm font-medium text-slate-800 dark:border-slate-800 dark:text-slate-100"
              >
                可邀请账号
              </div>
              <div v-if="inviteLoading" class="px-4 py-8 text-center text-sm text-slate-400">
                搜索中...
              </div>
              <div
                v-else-if="inviteCandidates.length === 0"
                class="px-4 py-8 text-center text-sm text-slate-400"
              >
                暂无可邀请用户
              </div>
              <div
                v-else
                class="max-h-[320px] overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800"
              >
                <div
                  v-for="user in inviteCandidates"
                  :key="user.id"
                  class="flex items-center justify-between gap-3 px-4 py-3"
                >
                  <div class="min-w-0">
                    <div class="truncate text-sm font-medium text-slate-800 dark:text-slate-100">
                      {{ user.nickname || user.username }}
                    </div>
                    <div class="truncate text-xs text-slate-500 dark:text-slate-400">
                      {{ user.username }}
                      <span v-if="user.email">· {{ user.email }}</span>
                    </div>
                  </div>
                  <button
                    class="rounded-lg border border-brandColor px-3 py-1.5 text-sm font-medium text-brandColor transition hover:bg-brandColor/5"
                    @click="handleInviteMember(user)"
                  >
                    邀请
                  </button>
                </div>
              </div>
            </div>
          </div>

          <div class="space-y-4">
            <div class="rounded-xl border border-slate-200 dark:border-slate-800">
              <div
                class="border-b border-slate-200 px-4 py-3 text-sm font-medium text-slate-800 dark:border-slate-800 dark:text-slate-100"
              >
                当前成员
              </div>
              <div v-if="memberLoading" class="px-4 py-8 text-center text-sm text-slate-400">
                加载中...
              </div>
              <div
                v-else-if="tableMembers.length === 0"
                class="px-4 py-8 text-center text-sm text-slate-400"
              >
                暂未邀请其他成员
              </div>
              <div
                v-else
                class="max-h-[392px] overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800"
              >
                <div
                  v-for="member in tableMembers"
                  :key="member.id"
                  class="flex items-center justify-between gap-3 px-4 py-3"
                >
                  <div class="min-w-0">
                    <div class="truncate text-sm font-medium text-slate-800 dark:text-slate-100">
                      {{ member.nickname || member.username }}
                    </div>
                    <div class="truncate text-xs text-slate-500 dark:text-slate-400">
                      {{ member.username }}
                      <span v-if="member.email">· {{ member.email }}</span>
                    </div>
                  </div>
                  <div class="flex items-center gap-2">
                    <span
                      class="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-medium text-slate-600 dark:bg-slate-800 dark:text-slate-300"
                    >
                      只读
                    </span>
                    <button
                      class="rounded-lg px-3 py-1.5 text-sm font-medium text-red-500 transition hover:bg-red-50 dark:hover:bg-red-500/10"
                      @click="handleRemoveMember(member)"
                    >
                      移除
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 右键菜单 (表格/字段/视图/记录) -->
    <div
      v-if="contextMenu.show"
      class="feishu-context-menu"
      :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
    >
      <template v-for="item in contextMenu.items" :key="item.label">
        <div v-if="item.divider" class="feishu-context-menu-divider"></div>
        <div v-else-if="item.label === '__label'" class="feishu-context-menu-label">
          {{ item.text }}
        </div>
        <button
          v-else
          class="feishu-context-menu-item"
          :class="{ danger: item.danger }"
          @click="onContextMenuItemClick(item)"
        >
          <span class="menu-icon" :class="item.icon"></span>
          {{ item.label }}
        </button>
      </template>
    </div>

    <!-- 添加视图下拉菜单 (Teleport 到 body 避免 overflow 裁剪) -->
    <Teleport to="body">
      <div
        v-if="showAddViewMenu"
        class="fixed z-[100] w-44 bg-white dark:bg-gray-800 rounded-lg shadow-xl border border-gray-200 dark:border-gray-700 py-1"
        :style="{ left: addViewMenuPos.x + 'px', top: addViewMenuPos.y + 'px' }"
        @click.stop
      >
        <button
          v-for="vt in viewTypes"
          :key="vt.type"
          class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100 dark:hover:bg-gray-700 flex items-center gap-2"
          @click="handleCreateViewAndClose(vt.type)"
        >
          <span :class="vt.icon" class="text-gray-500"></span>
          {{ vt.label }}
        </button>
      </div>
    </Teleport>

    <!-- AI 洞察侧边栏 -->
    <AIInsightPanel
      :visible="showAiInsightPanel"
      :table-id="activePanelTableId"
      :tables="tables"
      @close="showAiInsightPanel = false"
    />

    <!-- 自动化面板 -->
    <AutomationPanel
      :visible="showAutomationPanel"
      :table-id="activePanelTableId"
      @close="showAutomationPanel = false"
    />

    <!-- 数据汇总面板 -->
    <DataSyncPanel
      :visible="showDataSyncPanel"
      :table-id="activePanelTableId"
      @close="showDataSyncPanel = false"
    />
  </div>
</template>

<script setup>
  import './themes/feishu.css'
  import {
    ref,
    computed,
    reactive,
    watch,
    onMounted,
    onUnmounted,
    nextTick,
    defineAsyncComponent,
  } from 'vue'
  import SmartTableSidebar from './components/SmartTableSidebar.vue'
  import SmartTableToolbar from './components/SmartTableToolbar.vue'
  import SmartTableViewTabs from './components/SmartTableViewTabs.vue'
  import CellRenderer from '@/views/smartTable/components/CellRenderer.vue'
  import CellEditor from '@/views/smartTable/components/CellEditor.vue'
  import GridCanvas from '@/components/smart-table/GridCanvas.vue'
  const CreateTableDialog = defineAsyncComponent(() => import('./components/CreateTableDialog.vue'))
  const AddFieldDialog = defineAsyncComponent(() => import('./components/AddFieldDialog.vue'))
  const RecordDialog = defineAsyncComponent(() => import('./components/RecordDialog.vue'))
  const FilterPanel = defineAsyncComponent(() => import('./components/FilterPanel.vue'))
  const SortPanel = defineAsyncComponent(() => import('./components/SortPanel.vue'))
  const GroupPanel = defineAsyncComponent(() => import('./components/GroupPanel.vue'))
  const ConditionalFormatPanel = defineAsyncComponent(
    () => import('./components/ConditionalFormatPanel.vue')
  )
  const FormCollectionView = defineAsyncComponent(
    () => import('./components/FormCollectionView.vue')
  )
  const StatisticsView = defineAsyncComponent(() => import('./components/StatisticsView.vue'))
  const CalendarView = defineAsyncComponent(() => import('./components/CalendarView.vue'))
  const DashboardBuilder = defineAsyncComponent(() => import('./components/DashboardBuilder.vue'))
  const AutomationPanel = defineAsyncComponent(() => import('./components/AutomationPanel.vue'))
  const DataSyncPanel = defineAsyncComponent(() => import('./components/DataSyncPanel.vue'))
  const AIInsightPanel = defineAsyncComponent(() => import('./components/AIInsightPanel.vue'))
  import {
    getSmartTables,
    getSmartTable,
    createSmartTable,
    updateSmartTable,
    deleteSmartTable,
    addTableField,
    updateTableField,
    deleteTableField,
    createTableView,
    updateTableView,
    deleteTableView,
    createTableRecord,
    updateTableRecord,
    deleteTableRecord,
    deleteTableRecords,
    createTableFromTemplate,
    aiAutofillField,
  } from '@/api/smartTable'
  import { useSmartTableSharing } from './composables/useSmartTableSharing.js'
  import { useSmartTableFiltering } from './composables/useSmartTableFiltering.js'
  import { buildFieldPanelSummary } from './composables/useSmartTableWorkbench.js'
  import {
    getFieldIcon,
    getFieldTypeLabel,
    getFieldDisplayValue,
    getRecordTitle,
    getRecordAccentColor as _getRecordAccentColor,
    recordColors,
    viewTypes,
    getRecordColorClass,
    exportData as _exportData,
    resolveGroupField,
  } from './composables/helpers.js'
  import { armOnboardingAutoStart, writeOnboardingFlowContext } from '@/composables/onboardingState'

  // ==================== 状态 ====================
  const SMART_TABLE_LAST_ID_KEY = 'smartTable:lastTableId'
  const SMART_TABLE_LAST_VIEW_KEY_PREFIX = 'smartTable:lastViewId:'
  const SMART_TABLE_FIRST_VISIT_HINT_KEY = 'smartTable:firstVisitHintSeen'
  const SMART_TABLE_ENTRY_TIP_DISMISSED_KEY = 'smartTable:entryTipDismissed'
  const SMART_TABLE_SIDEBAR_COLLAPSED_KEY = 'smartTable:sidebarCollapsed'
  const listLoading = ref(false)
  const detailLoading = ref(false)
  const tables = ref([])
  const currentTableId = ref(null)
  const tableData = ref(null)
  const currentViewId = ref(null)
  const showMobileTablePanel = ref(false)
  const showToolbarMoreSheet = ref(false)
  const isMobileWorkbench = ref(false)
  const isDesktopSidebarCollapsed = ref(
    localStorage.getItem(SMART_TABLE_SIDEBAR_COLLAPSED_KEY) === '1'
  )

  // 对话框/面板状态
  const showCreateDialog = ref(false)
  const showAddFieldDialog = ref(false)
  const showRecordDialog = ref(false)
  const showFieldManager = ref(false)
  const fieldPanelSearch = ref('')
  const collapsedFieldSectionKeys = ref([])
  const showEditFieldDialog = ref(false)
  const showCardPreviewConfig = ref(false)
  const showEditTableDialog = ref(false)
  const showAddViewMenu = ref(false)
  const rowHeight = ref(localStorage.getItem('smartTableRowHeight') || 'standard')
  const showColorPicker = ref(false)
  const addViewMenuPos = reactive({ x: 0, y: 0 })
  const lastActiveTableId = ref(localStorage.getItem(SMART_TABLE_LAST_ID_KEY) || null)
  const showSmartTableEntryTip = ref(
    localStorage.getItem(SMART_TABLE_ENTRY_TIP_DISMISSED_KEY) !== '1'
  )
  const hasSeenSmartTableFirstVisitHint = ref(
    localStorage.getItem(SMART_TABLE_FIRST_VISIT_HINT_KEY) === '1'
  )
  const getTableViewStorageKey = tableId =>
    tableId ? `${SMART_TABLE_LAST_VIEW_KEY_PREFIX}${tableId}` : null

  // 筛选/排序 — via composable
  const selectedRecords = ref([])
  const selectAll = ref(false)

  // 单元格编辑 & 导航
  const editingRecord = ref(null)
  const colorPickerRecord = ref(null)
  const colorPickerPos = reactive({ x: 0, y: 0 })
  const editingCell = ref(null)
  const focusedCell = ref(null)
  const expandedRecord = ref(null)
  const resizingField = ref(null)
  const resizeStartX = ref(0)
  const resizeStartWidth = ref(0)

  // AI 面板状态
  const showAiInsightPanel = ref(false)
  const showAutomationPanel = ref(false)
  const showDataSyncPanel = ref(false)
  const aiAutofilling = ref(false)
  const savingCardPreviewConfig = ref(false)
  const cardPreviewConfigForm = reactive({
    groupBy: '',
    limit: 3,
    fieldKeys: [],
  })

  // 撤销/重做历史栈 (Phase 2.3)
  const undoStack = ref([])
  const redoStack = ref([])
  const MAX_UNDO = 50

  function pushUndo(action) {
    undoStack.value.push(action)
    if (undoStack.value.length > MAX_UNDO) undoStack.value.shift()
    redoStack.value = []
  }

  function handleUndo() {
    if (!undoStack.value.length) return
    const action = undoStack.value.pop()
    redoStack.value.push(action)
    applyUndoAction(action, true)
  }

  function handleRedo() {
    if (!redoStack.value.length) return
    const action = redoStack.value.pop()
    undoStack.value.push(action)
    applyUndoAction(action, false)
  }

  async function applyUndoAction(action, isUndo) {
    if (!canManageCurrentTable.value) return
    if (action.type === 'cellEdit') {
      const val = isUndo ? action.oldValue : action.newValue
      try {
        await updateTableRecord(currentTableId.value, action.recordId, { [action.fieldKey]: val })
        const rec = tableData.value?.records?.find(r => r.id === action.recordId)
        if (rec?.data) rec.data[action.fieldKey] = val
      } catch (_error) {
        /* noop */
      }
    }
  }

  // 视图重命名
  const viewRenameRequest = ref({ id: null, token: 0 })
  const renamingFieldId = ref(null)
  const renameFieldName = ref('')

  // 编辑字段表单
  const editFieldForm = reactive({
    id: null,
    name: '',
    fieldType: 'text',
    width: 150,
    options: [],
  })

  // 编辑表格表单
  const editTableForm = reactive({
    id: null,
    name: '',
    description: '',
  })
  const focusedFieldId = ref(null)

  // 右键菜单
  const contextMenu = reactive({
    show: false,
    x: 0,
    y: 0,
    items: [],
  })

  // 列冻结
  const frozenFields = ref(new Set())

  function toggleFreezeField(fieldKey) {
    if (frozenFields.value.has(fieldKey)) {
      frozenFields.value.delete(fieldKey)
    } else {
      frozenFields.value.add(fieldKey)
    }
    frozenFields.value = new Set(frozenFields.value)
  }

  // checkbox(40) + rownum(40) = 80px offset before fields
  function getFrozenLeft(fieldKey) {
    const fields = tableData.value?.fields || []
    let left = 72
    for (const f of fields) {
      if (f.fieldKey === fieldKey) break
      if (frozenFields.value.has(f.fieldKey)) {
        left += getFieldColumnWidth(f)
      }
    }
    return left
  }

  function getFieldColumnWidth(field) {
    const rawWidth = Number(field?.width) || 150
    const minWidth = field?.id === primaryFieldId.value ? 220 : 148
    return Math.max(rawWidth, minWidth)
  }

  function getGridFieldStateLabel(field) {
    const sortDirection = getFieldSortDirection(field.fieldKey)
    if (sortDirection) {
      return sortDirection === 'asc' ? '升序' : '降序'
    }
    if (getFieldFilterOperator(field.fieldKey)) return '筛选'
    if (groupByField.value === field.fieldKey) return '分组'
    if (field.required) return '必填'
    return ''
  }

  function getGridFieldStateTone(field) {
    const sortDirection = getFieldSortDirection(field.fieldKey)
    if (sortDirection) return 'st-th-state-pill--sort'
    if (getFieldFilterOperator(field.fieldKey)) return 'st-th-state-pill--filter'
    if (groupByField.value === field.fieldKey) return 'st-th-state-pill--group'
    if (field.required) return 'st-th-state-pill--required'
    return ''
  }

  function openRowContextMenu(e, row) {
    contextMenu.x = Math.min(e.clientX, window.innerWidth - 200)
    contextMenu.y = Math.min(e.clientY, window.innerHeight - 300)
    contextMenu.items = [
      { label: '展开记录', icon: 'icon-expand', action: () => expandRecord(row) },
      { divider: true },
      { label: '在上方插入行', icon: 'icon-add', action: () => openRecordDialog() },
      { label: '在下方插入行', icon: 'icon-add', action: () => openRecordDialog() },
      { divider: true },
      { label: '复制行', icon: 'icon-copy', action: () => duplicateRecord(row) },
      { divider: true },
      { label: '删除行', icon: 'icon-delete', danger: true, action: () => deleteRecord(row._id) },
    ]
    contextMenu.show = true
  }

  function onContextMenuItemClick(item) {
    try {
      item?.action?.()
    } finally {
      contextMenu.show = false
    }
  }

  // 看板拖拽
  const dragRecord = ref(null)

  // ==================== 计算属性 ====================
  const currentView = computed(() => {
    if (!tableData.value?.views) return null
    return tableData.value.views.find(v => String(v.id) === String(currentViewId.value))
  })
  const hiddenFieldKeys = computed(() =>
    Array.isArray(currentView.value?.config?.hiddenFieldKeys)
      ? currentView.value.config.hiddenFieldKeys.filter(Boolean)
      : []
  )
  const hiddenFieldKeySet = computed(() => new Set(hiddenFieldKeys.value))
  const currentViewDescriptor = computed(() => {
    const descriptorMap = {
      grid: {
        label: '表格视图',
        tone: 'grid',
        summary: '适合高密度录入、批量编辑和字段级配置。',
        tags: ['高密度编辑', '批量操作', '字段控制'],
      },
      kanban: {
        label: '看板视图',
        tone: 'kanban',
        summary: '适合围绕状态流转和拖拽推进进行过程管理。',
        tags: ['状态流转', '拖拽调度', '分列浏览'],
      },
      form: {
        label: '表单视图',
        tone: 'form',
        summary: '适合把当前表发布成结构化采集入口。',
        tags: ['结构化采集', '字段校验', '外部提交'],
      },
      grouped: {
        label: '分组视图',
        tone: 'grouped',
        summary: '适合围绕分类、阶段或负责人快速审阅聚合结果。',
        tags: ['分组聚合', '层级浏览', '快速折叠'],
      },
      dashboard: {
        label: '仪表盘视图',
        tone: 'dashboard',
        summary: '适合围绕关键图表、KPI 和业务信号构建总览面板。',
        tags: ['指标总览', '业务信号', '图表看板'],
      },
      gallery: {
        label: '画廊视图',
        tone: 'gallery',
        summary: '适合图片、封面和更强视觉卡片场景。',
        tags: ['卡片浏览', '视觉优先', '封面展示'],
      },
      calendar: {
        label: '日历视图',
        tone: 'calendar',
        summary: '适合围绕日期计划和时间排程组织记录。',
        tags: ['时间排程', '日期驱动', '计划视图'],
      },
      statistics: {
        label: '统计视图',
        tone: 'statistics',
        summary: '适合围绕关键指标快速理解表中数据分布。',
        tags: ['指标聚合', '趋势观察', '分析导向'],
      },
    }
    return (
      descriptorMap[currentView.value?.viewType] || {
        label: '智能工作台',
        tone: 'neutral',
        summary: '围绕字段、记录和视图形成统一的数据工作台。',
        tags: ['多视图', '字段系统', '数据协作'],
      }
    )
  })
  const currentTableLabel = computed(
    () => tables.value.find(item => item.id === currentTableId.value)?.name || '未选择表格'
  )
  const _currentTableDescription = computed(() => {
    const description = tableData.value?.table?.description?.trim()
    return description || currentViewDescriptor.value.summary
  })
  const lastActiveTableName = computed(() => {
    if (!lastActiveTableId.value) return ''
    return (
      tables.value.find(item => String(item.id) === String(lastActiveTableId.value))?.name ||
      currentTableLabel.value
    )
  })

  const currentPermissionRole = computed(
    () => tableData.value?.permissionRole || tableData.value?.table?.permissionRole || null
  )
  const canManageCurrentTable = computed(() =>
    Boolean(tableData.value?.canManage || tableData.value?.table?.canManage)
  )
  const activePanelTableId = computed(() => {
    const id = Number(tableData.value?.table?.id)
    return Number.isFinite(id) && id > 0 ? id : null
  })
  const isViewer = computed(() => currentPermissionRole.value === 'viewer')

  function showPermissionToast(message = '仅创建人可执行此操作') {
    window.$toast?.error?.(message)
  }

  function ensureCanManageAction(message = '仅创建人可执行此操作') {
    if (canManageCurrentTable.value) return true
    showPermissionToast(message)
    return false
  }

  // --- Composables ---
  const gridData = computed(() => {
    if (!tableData.value?.records) return []
    return tableData.value.records.map(record => ({
      _id: record.id,
      id: record.id,
      data: record.data || {},
      ...record.data,
    }))
  })

  const filtering = useSmartTableFiltering(tableData, gridData)
  const {
    searchKeyword,
    activeFilters,
    activeSorts,
    groupByField,
    collapsedGroups,
    showFilterPanel,
    showSortPanel,
    showGroupPanel,
    groupedViewField,
    conditionalFormats,
    showCondFormatPanel,
    filteredRecords,
    filteredGridData,
    groupedGridData,
    groupedRecords,
    setGroupBy,
    applyFilters,
    applySorts,
  } = filtering
  const _currentViewTags = computed(() => currentViewDescriptor.value.tags || [])
  const GRID_SEQUENCE_FIELD = Object.freeze({
    id: '__sequence__',
    fieldKey: '__sequence__',
    name: '序号',
    fieldType: 'auto_number',
    type: 'number',
    width: 72,
    isSequence: true,
  })
  function normalizeFieldNameForGrid(value) {
    return String(value || '')
      .trim()
      .toLowerCase()
      .replace(/\s+/g, '')
  }

  function isAutoSequenceField(field) {
    const fieldType = normalizeFieldNameForGrid(field?.fieldType || field?.type)
    const fieldKey = normalizeFieldNameForGrid(field?.fieldKey)
    const fieldName = normalizeFieldNameForGrid(field?.name || field?.label)
    return (
      fieldType === 'auto_number' ||
      fieldKey === '__sequence__' ||
      fieldKey.includes('sequence') ||
      fieldKey.includes('serial') ||
      fieldName === '序号' ||
      fieldName === '编号'
    )
  }

  function isGridSequenceField(field) {
    return Boolean(field?.isSequence || isAutoSequenceField(field))
  }

  function isGridCheckboxLikeField(field) {
    const rawType = String(field?.fieldType || field?.type || '')
      .trim()
      .toLowerCase()
      .replace(/[\s-]+/g, '_')
    return ['checkbox', 'boolean', 'switch', 'toggle', 'check', 'check_box', 'bool'].includes(
      rawType
    )
  }

  function isLikelyNameAliasField(field) {
    const fieldType = normalizeFieldNameForGrid(field?.fieldType || field?.type)
    const fieldKey = normalizeFieldNameForGrid(field?.fieldKey)
    const fieldName = normalizeFieldNameForGrid(field?.name || field?.label)
    const keyLooksLikeName = fieldKey === 'field_name' || fieldKey === 'name'
    const labelLooksLikeName = fieldName === '名称' || fieldName === 'name'
    return (keyLooksLikeName || labelLooksLikeName) && (fieldType === 'text' || !fieldType)
  }

  const visibleGridFields = computed(() => {
    const sourceFields = normalizedFields.value.filter(
      field => field?.fieldKey && !hiddenFieldKeySet.value.has(field.fieldKey)
    )
    const hasTitleField = sourceFields.some(
      field => normalizeFieldNameForGrid(field?.fieldKey) === 'field_title'
    )
    const seenFieldKeys = new Set()
    const seenFieldNames = new Set()
    const dedupedFields = []

    for (const field of sourceFields) {
      const fieldKey = normalizeFieldNameForGrid(field?.fieldKey)
      if (!fieldKey || seenFieldKeys.has(fieldKey)) continue
      seenFieldKeys.add(fieldKey)

      if (isAutoSequenceField(field)) {
        continue
      }

      if (hasTitleField && isLikelyNameAliasField(field)) {
        continue
      }

      const displayName = normalizeFieldNameForGrid(field?.name || field?.label)
      if (displayName && seenFieldNames.has(displayName)) {
        continue
      }
      if (displayName) {
        seenFieldNames.add(displayName)
      }

      dedupedFields.push(field)
    }

    return [GRID_SEQUENCE_FIELD, ...dedupedFields]
  })
  function estimateCanvasTextWidth(value) {
    const text = String(value ?? '')
    let width = 0
    for (const ch of text) {
      if (/[\u3400-\u4dbf\u4e00-\u9fff\uf900-\ufaff]/.test(ch)) {
        width += 14
      } else if (/[A-Z]/.test(ch)) {
        width += 8.5
      } else if (/[a-z0-9]/.test(ch)) {
        width += 7.2
      } else if (/\s/.test(ch)) {
        width += 4
      } else {
        width += 6
      }
    }
    return width
  }
  function extractGridFieldValue(record, field, fieldIndex) {
    if (!record || !field) return ''
    const key = field.id || field.key || field.fieldKey || fieldIndex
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
    if (Array.isArray(raw)) return raw.join('、')
    if (typeof raw === 'boolean') return raw ? '是' : '否'
    if (raw && typeof raw === 'object') {
      return raw.label || raw.name || raw.title || raw.value || ''
    }
    return raw ?? ''
  }
  const gridColumnWidthMap = computed(() => {
    const widthMap = {}
    visibleGridFields.value.forEach((field, index) => {
      widthMap[index] = resolveGridColumnWidth(field, filteredGridData.value, index)
    })
    return widthMap
  })
  const gridCanvasRows = computed(() => {
    if (!groupByField.value || !groupedGridData.value) {
      return filteredGridData.value
    }

    const rows = []
    let groupIndex = 0
    for (const [groupLabel, records] of Object.entries(groupedGridData.value)) {
      const normalizedRecords = Array.isArray(records) ? records : []
      const key = String(groupLabel ?? '(空)')
      rows.push({
        _id: `__group__${groupIndex}__${key}`,
        id: `__group__${groupIndex}__${key}`,
        data: {},
        __groupHeader: true,
        __groupKey: key,
        __groupLabel: key,
        __groupCount: normalizedRecords.length,
        __groupCollapsed: collapsedGroups.value.has(key),
      })

      if (!collapsedGroups.value.has(key)) {
        rows.push(...normalizedRecords)
      }
      groupIndex += 1
    }

    return rows
  })

  function isGridGroupHeaderRow(row) {
    return Boolean(row?.__groupHeader)
  }

  function getGridCanvasRow(rowIndex) {
    return gridCanvasRows.value[rowIndex] || null
  }

  function findNextGridDataRow(startRow, step = 1) {
    const rows = gridCanvasRows.value
    if (!rows.length) return -1
    const normalizedStep = step >= 0 ? 1 : -1
    let rowIndex = Math.min(Math.max(startRow, 0), rows.length - 1)
    while (rowIndex >= 0 && rowIndex < rows.length) {
      if (!isGridGroupHeaderRow(rows[rowIndex])) return rowIndex
      rowIndex += normalizedStep
    }
    return -1
  }

  const activeCanvasCell = computed(() => {
    if (!focusedCell.value) return null

    const maxRow = gridCanvasRows.value.length - 1
    const maxCol = visibleGridFields.value.length - 1
    if (maxRow < 0 || maxCol < 0) return null

    const clampedRow = Math.min(focusedCell.value.row, maxRow)
    const activeRow = isGridGroupHeaderRow(getGridCanvasRow(clampedRow))
      ? findNextGridDataRow(clampedRow, 1)
      : clampedRow
    if (activeRow < 0) return null

    return {
      rowIndex: activeRow,
      colIndex: Math.min(focusedCell.value.col, maxCol),
    }
  })
  const _viewRailSummary = computed(() => {
    if (selectedRecords.value.length > 0) {
      return `当前已选中 ${selectedRecords.value.length} 条记录，可以继续调整筛选、排序、分组或密度，而不必离开当前工作区。`
    }

    if (groupByField.value) {
      return `当前按 ${groupedViewFieldLabel.value || '字段'} 聚合视图，适合围绕阶段、分类或负责人快速收敛。`
    }

    if (activeFilters.value.length || activeSorts.value.length) {
      const fragments = []
      if (activeFilters.value.length) {
        fragments.push(`${activeFilters.value.length} 个筛选条件`)
      }
      if (activeSorts.value.length) {
        fragments.push(`${activeSorts.value.length} 个排序规则`)
      }
      return `当前视图已叠加 ${fragments.join(' 与 ')}，工作区会优先呈现更相关的记录。`
    }

    return `${currentViewDescriptor.value.summary} 当前保持 ${rowHeightLabel.value} 密度，可直接切换为更紧凑或更舒展的浏览节奏。`
  })
  const _viewRailPills = computed(() => {
    const pills = [
      { label: currentViewDescriptor.value.label, tone: 'primary' },
      { label: rowHeightLabel.value, tone: 'density' },
      { label: `${normalizedFields.value.length} 字段`, tone: 'neutral' },
      { label: `${filteredGridData.value.length} 记录`, tone: 'neutral' },
    ]

    if (activeFilters.value.length) {
      pills.push({ label: `${activeFilters.value.length} 个筛选`, tone: 'filter' })
    }
    if (activeSorts.value.length) {
      pills.push({ label: `${activeSorts.value.length} 个排序`, tone: 'sort' })
    }
    if (groupByField.value) {
      pills.push({ label: '分组中', tone: 'group' })
    }
    if (showFieldManager.value) {
      pills.push({ label: '字段面板已展开', tone: 'field' })
    }

    return pills
  })
  const hasSearchFocus = computed(() => Boolean(searchKeyword.value.trim()))
  const hasActiveViewRecipe = computed(
    () =>
      hasSearchFocus.value ||
      activeFilters.value.length > 0 ||
      activeSorts.value.length > 0 ||
      Boolean(groupByField.value)
  )
  const sceneStrategyBadge = computed(() => {
    if (selectedRecords.value.length > 0) return '批量上下文'
    if (hasActiveViewRecipe.value) return '已塑形'
    return '默认浏览'
  })
  const sceneStrategyTitle = computed(() => {
    switch (currentView.value?.viewType) {
      case 'kanban':
        return groupByField.value
          ? `看板正按 ${groupedViewFieldLabel.value || '字段'} 形成流程泳道`
          : '看板依赖可分组字段来生成可拖拽的流程列'
      case 'grouped':
        return groupedRecords.value.length
          ? `当前聚合视图正按 ${groupedViewFieldLabel.value || '字段'} 组织记录区块`
          : '当前分组字段还没有形成可浏览的聚合结果'
      case 'gallery':
        return mediaFieldCount.value
          ? '画廊已经具备视觉字段，可以继续塑造成更强卡片浏览'
          : '画廊仍偏文本视图，建议补充媒体字段或封面信息'
      case 'statistics':
        return hasActiveViewRecipe.value
          ? '当前分析视角已经被搜索、筛选或排序收敛'
          : '当前统计面板仍在全量浏览上下文中'
      case 'calendar':
        return dateFieldCount.value
          ? '当前日历已经具备时间字段，可以围绕计划和排程继续组织记录'
          : '当前日历还缺少足够的日期字段来承载时间视图'
      case 'dashboard':
        return hasActiveViewRecipe.value
          ? '当前仪表盘正在解释一个已收敛的数据切片'
          : '当前仪表盘仍在全量视角下展示业务指标'
      default:
        return '当前场景保持可调优工作台状态'
    }
  })
  const sceneStrategyDescription = computed(() => {
    switch (currentView.value?.viewType) {
      case 'kanban':
        return '优先确保状态字段离散且稳定，再通过筛选或分组让流程推进更清楚。'
      case 'grouped':
        return '优先选择离散值清晰的字段做聚合，再决定是否叠加筛选，让每个组都保持可读。'
      case 'gallery':
        return '优先提升卡片封面和主字段信息密度，再决定是否用筛选把结果收敛到特定集合。'
      case 'statistics':
        return '这里集中展示分析前的上下文，避免在解释图表时忽略当前视图已经叠加的筛选条件。'
      case 'calendar':
        return '先确认日期字段足够稳定，再把筛选和自动化叠到时间视图上，避免计划面板失真。'
      case 'dashboard':
        return '仪表盘本身不创造结论，它只是解释当前配方下的数据，因此需要把上下文显式展示出来。'
      default:
        return ''
    }
  })
  const sceneStrategyPills = computed(() => {
    const pills = [
      { label: currentViewDescriptor.value.label, tone: 'primary' },
      { label: `${filteredRecords.value.length} 条记录`, tone: 'neutral' },
    ]

    if (
      ['kanban', 'gallery', 'grouped'].includes(currentView.value?.viewType) &&
      currentCardPreviewFields.value.length
    ) {
      pills.push({ label: `预览 · ${currentCardPreviewFields.value.length} 字段`, tone: 'info' })
    }

    if (hasSearchFocus.value) {
      pills.push({ label: `搜索 · ${searchKeyword.value.trim()}`, tone: 'search' })
    }
    if (activeFilters.value.length) {
      pills.push({ label: `${activeFilters.value.length} 条筛选`, tone: 'filter' })
    }
    if (activeSorts.value.length) {
      pills.push({ label: `${activeSorts.value.length} 条排序`, tone: 'sort' })
    }
    if (groupByField.value) {
      pills.push({ label: `分组 · ${groupedViewFieldLabel.value || '当前字段'}`, tone: 'group' })
    }

    return pills
  })
  const sceneStrategyCards = computed(() => {
    switch (currentView.value?.viewType) {
      case 'kanban':
        return [
          {
            label: '流程列',
            value: `${kanbanOptions.value.length}`,
            hint: kanbanOptions.value.length
              ? '当前看板已经具备可落位的泳道结构'
              : '还没有形成可拖拽的列结构',
          },
          {
            label: '推进方式',
            value: canManageCurrentTable.value ? '可拖拽推进' : '只读检查',
            hint: canManageCurrentTable.value ? '可以直接拖动记录改变状态' : '当前只能查看流程分布',
          },
          {
            label: '卡片预览',
            value: currentCardPreviewFields.value.length
              ? `${currentCardPreviewFields.value.length} 个字段`
              : '动态预览',
            hint: currentCardPreviewSummary.value || '会按记录内容补充可读字段',
          },
        ]
      case 'gallery':
        return [
          {
            label: '媒体字段',
            value: `${mediaFieldCount.value}`,
            hint: mediaFieldCount.value
              ? '可作为封面、缩略图或视觉主信息'
              : '建议补充图片、附件或媒体类字段',
          },
          {
            label: '可预览记录',
            value: `${galleryPreviewCount.value}`,
            hint: galleryPreviewCount.value
              ? '已经有记录具备更强的视觉展示潜力'
              : '当前卡片更依赖文本字段表达',
          },
          {
            label: '卡片预览',
            value: currentCardPreviewFields.value.length
              ? `${currentCardPreviewFields.value.length} 个字段`
              : '动态预览',
            hint: currentCardPreviewSummary.value || '会按记录内容补充卡片信息',
          },
        ]
      case 'statistics':
        return [
          {
            label: '分析样本',
            value: `${filteredRecords.value.length}`,
            hint: hasActiveViewRecipe.value
              ? '样本解读应结合当前搜索和筛选上下文'
              : '当前处于全量分析视角',
          },
          {
            label: '字段规模',
            value: `${normalizedFields.value.length}`,
            hint: '影响可以进入统计组件的维度与指标范围',
          },
          {
            label: '分析焦点',
            value: hasActiveViewRecipe.value ? '已聚焦' : '待聚焦',
            hint: hasActiveViewRecipe.value
              ? '可以直接围绕当前配方继续提问 AI'
              : '建议先加筛选，再看趋势更有意义',
          },
        ]
      case 'grouped':
        return [
          {
            label: '分组字段',
            value: groupedViewFieldLabel.value,
            hint: '直接决定记录会被聚合成哪些区块',
          },
          {
            label: '可见分组',
            value: `${groupedRecords.value.length}`,
            hint: groupedRecords.value.length
              ? '当前已经生成可展开或折叠的聚合组'
              : '当前字段下还没有形成可浏览的分组结果',
          },
          {
            label: '卡片预览',
            value: currentCardPreviewFields.value.length
              ? `${currentCardPreviewFields.value.length} 个字段`
              : '动态预览',
            hint: currentCardPreviewSummary.value || '围绕当前分组补充最有辨识度的字段',
          },
        ]
      case 'calendar':
        return [
          {
            label: '日期字段',
            value: `${dateFieldCount.value}`,
            hint: dateFieldCount.value ? '已有字段可承载计划和排程' : '建议先补充日期或时间类字段',
          },
          {
            label: '计划样本',
            value: `${filteredRecords.value.length}`,
            hint: hasActiveViewRecipe.value
              ? '当前排程结果已受配方影响'
              : '当前按全量记录进入日历视图',
          },
          {
            label: '执行联动',
            value: canManageCurrentTable.value ? '可继续自动化' : '只读查看',
            hint: canManageCurrentTable.value
              ? '适合把提醒和状态流转接入时间节点'
              : '当前更适合检视计划分布',
          },
        ]
      case 'dashboard':
        return [
          {
            label: '图表样本',
            value: `${filteredRecords.value.length}`,
            hint: hasActiveViewRecipe.value
              ? '图表基于当前收敛后的数据切片'
              : '图表基于全量数据样本',
          },
          {
            label: '分析维度',
            value: `${normalizedFields.value.length}`,
            hint: '影响可构建的指标卡、趋势图和聚合方式',
          },
          {
            label: '洞察焦点',
            value: hasActiveViewRecipe.value ? '已限定' : '待限定',
            hint: hasActiveViewRecipe.value
              ? '现在适合继续围绕异常和趋势提问'
              : '建议先加筛选，再读图表更有效',
          },
        ]
      default:
        return []
    }
  })
  const _workspaceHeroMetrics = computed(() => [
    {
      label: '当前记录',
      value: `${filteredGridData.value.length}`,
      hint:
        activeFilters.value.length || activeSorts.value.length || groupByField.value
          ? '基于当前筛选/排序/分组视图'
          : '当前视图中的可见记录数',
    },
    {
      label: '字段系统',
      value: `${tableData.value?.fields?.length || 0}`,
      hint: '当前表的字段总数与结构规模',
    },
    {
      label: '视图数量',
      value: `${tableData.value?.views?.length || 0}`,
      hint: '表格、看板、表单等视图总量',
    },
    {
      label: '当前状态',
      value: selectedRecords.value.length ? `${selectedRecords.value.length} 条已选择` : '待操作',
      hint:
        selectedRecords.value.length > 0
          ? '当前处于批量上下文'
          : canManageCurrentTable.value
            ? '可以继续录入、筛选或配置字段'
            : '当前页面处于只读浏览状态',
    },
  ])
  const groupedViewFieldLabel = computed(() => {
    const activeFieldKey = supportsViewGrouping(currentView.value?.viewType)
      ? resolveConfigurableGroupField(currentView.value) || groupedViewField.value
      : groupedViewField.value

    return normalizedFields.value.find(field => field.fieldKey === activeFieldKey)?.name || '未设置'
  })
  const dateFieldCount = computed(
    () =>
      normalizedFields.value.filter(field => ['date', 'datetime'].includes(field.fieldType)).length
  )
  const mediaFieldCount = computed(
    () =>
      normalizedFields.value.filter(field =>
        ['image', 'attachment', 'file', 'media'].includes(field.fieldType)
      ).length
  )
  const galleryPreviewCount = computed(() => {
    if (!mediaFieldCount.value) return 0

    return filteredRecords.value.filter(record =>
      normalizedFields.value.some(
        field =>
          ['image', 'attachment', 'file', 'media'].includes(field.fieldType) &&
          record?.data?.[field.fieldKey]
      )
    ).length
  })
  const currentSceneHighlights = computed(() => {
    const filterContext =
      activeFilters.value.length || activeSorts.value.length || groupByField.value
        ? '已叠加当前筛选、排序或分组上下文'
        : '当前没有叠加额外筛选上下文'

    switch (currentView.value?.viewType) {
      case 'kanban':
        return [
          {
            label: '流程列',
            value: `${kanbanOptions.value.length}`,
            hint: '基于当前分组选项生成拖拽泳道',
          },
          {
            label: '看板记录',
            value: `${filteredRecords.value.length}`,
            hint: filterContext,
          },
          {
            label: '当前权限',
            value: canManageCurrentTable.value ? '可拖拽' : '只读',
            hint: canManageCurrentTable.value ? '支持推进状态和新建记录' : '仅可浏览当前流程',
          },
        ]
      case 'form':
        return [
          {
            label: '可填问题',
            value: `${normalizedFields.value.length}`,
            hint: '用户打开表单后会看到的问题数量',
          },
          {
            label: '必答问题',
            value: `${fieldPanelSummary.value.requiredCount}`,
            hint: '带 * 的问题，未填写时不能提交',
          },
          {
            label: '当前模式',
            value: canManageCurrentTable.value ? '编辑中' : '预览中',
            hint: canManageCurrentTable.value ? '你可以调整表单内容并分享' : '当前账号只能查看',
          },
        ]
      case 'gallery':
        return [
          {
            label: '卡片数量',
            value: `${filteredRecords.value.length}`,
            hint: '当前画廊中可浏览的记录总数',
          },
          {
            label: '媒体字段',
            value: `${mediaFieldCount.value}`,
            hint: mediaFieldCount.value ? '可作为封面或视觉主信息来源' : '当前主要依赖文本字段展示',
          },
          {
            label: '可预览记录',
            value: `${galleryPreviewCount.value}`,
            hint: '包含媒体内容或可形成视觉卡片的记录',
          },
        ]
      case 'grouped':
        return [
          {
            label: '分组字段',
            value: groupedViewFieldLabel.value,
            hint: '当前聚合浏览所使用的字段',
          },
          {
            label: '分组数量',
            value: `${groupedRecords.value.length}`,
            hint: '可展开或折叠的聚合区块数',
          },
          {
            label: '折叠状态',
            value: `${collapsedGroups.value.size}`,
            hint: '已被收起的分组数量',
          },
        ]
      case 'statistics':
        return [
          {
            label: '统计样本',
            value: `${filteredRecords.value.length}`,
            hint: '当前分析面板可用记录数',
          },
          {
            label: '分析字段',
            value: `${normalizedFields.value.length}`,
            hint: '可以参与统计维度和指标计算的字段规模',
          },
          {
            label: '分析上下文',
            value: activeFilters.value.length || activeSorts.value.length ? '已收敛' : '全量视图',
            hint: filterContext,
          },
        ]
      case 'calendar':
        return [
          {
            label: '日期字段',
            value: `${dateFieldCount.value}`,
            hint: '可驱动排期和日历布局的字段数量',
          },
          {
            label: '排程记录',
            value: `${filteredRecords.value.length}`,
            hint: '当前日历面板中的记录总数',
          },
          {
            label: '时间视图',
            value: dateFieldCount.value ? '已启用' : '待配置',
            hint: dateFieldCount.value ? '已有日期字段可承载时间计划' : '建议先补充日期类字段',
          },
        ]
      case 'dashboard':
        return [
          {
            label: '图表样本',
            value: `${filteredRecords.value.length}`,
            hint: '用于构建 KPI 和图表的数据基础',
          },
          {
            label: '数据维度',
            value: `${normalizedFields.value.length}`,
            hint: '当前仪表盘可以提取的字段维度',
          },
          {
            label: '业务焦点',
            value: `${tableData.value?.views?.length || 0} 个视图`,
            hint: '可从多视图切换回主工作台继续钻取',
          },
        ]
      default:
        return []
    }
  })
  const rowHeightLabel = computed(
    () =>
      ({
        compact: '紧凑',
        standard: '标准',
        comfortable: '舒适',
      })[rowHeight.value] || '标准'
  )
  const _gridStatusTitle = computed(() =>
    selectedRecords.value.length > 0
      ? `已选择 ${selectedRecords.value.length} 条记录`
      : `${filteredGridData.value.length} 条记录正在视图中`
  )
  const _gridStatusDescription = computed(() => {
    if (selectedRecords.value.length > 0) {
      return canManageCurrentTable.value
        ? '你可以直接执行 AI 填充、自动化编排或批量删除，不需要离开当前网格。'
        : '当前处于只读批量上下文，可继续查看 AI 洞察或取消选择。'
    }

    if (groupByField.value) {
      return `当前按 ${groupedViewFieldLabel.value || '字段'} 聚合浏览，可切回自由网格继续录入。`
    }

    if (activeFilters.value.length || activeSorts.value.length) {
      return '当前结果已被筛选或排序塑形，适合继续精读和逐列处理。'
    }

    return canManageCurrentTable.value
      ? '工作台已就绪，可直接录入、筛选字段并切换到 AI 或自动化工作流。'
      : '当前为只读浏览模式，可专注查看数据结构和结果状态。'
  })
  const _gridStatusPills = computed(() => {
    const pills = [
      { label: `${tableData.value?.fields?.length || 0} 字段`, tone: 'neutral' },
      { label: `${rowHeightLabel.value}密度`, tone: 'neutral' },
    ]

    if (activeFilters.value.length) {
      pills.push({ label: `${activeFilters.value.length} 筛选`, tone: 'filter' })
    }
    if (activeSorts.value.length) {
      pills.push({ label: `${activeSorts.value.length} 排序`, tone: 'sort' })
    }
    if (groupByField.value) {
      pills.push({ label: '分组浏览', tone: 'group' })
    }

    return pills
  })
  const primarySortSummary = computed(() => {
    if (!activeSorts.value.length) return ''
    const [primarySort] = activeSorts.value
    const field = normalizedFields.value.find(item => item.fieldKey === primarySort.field)
    if (!field) return ''
    return `${field.name} ${primarySort.direction === 'desc' ? '降序' : '升序'}`
  })
  const totalRecordCount = computed(() => tableData.value?.records?.length || 0)
  const gridEmptyStateVariant = computed(() => {
    if (!totalRecordCount.value) return 'blank'
    if (hasSearchFocus.value || activeFilters.value.length) return 'filtered'
    if (groupByField.value) return 'grouped'
    return 'blank'
  })
  const gridEmptyStateTitle = computed(() => {
    if (gridEmptyStateVariant.value === 'filtered') {
      return '当前配方把结果收得太窄了'
    }
    if (gridEmptyStateVariant.value === 'grouped') {
      return '这个分组视角暂时没有可展示的内容'
    }
    return '这个视图还没有记录'
  })
  const gridEmptyStateDescription = computed(() => {
    if (gridEmptyStateVariant.value === 'filtered') {
      return '表里其实有记录，只是当前搜索词或筛选条件把结果全部收掉了。可以回退一层，再继续塑形。'
    }
    if (gridEmptyStateVariant.value === 'grouped') {
      return '当前分组更像一个视角而不是数据源。先取消分组，或者换一个更适合聚合的字段继续浏览。'
    }
    return '可以先录入一条记录，或者先调整字段结构，让这个表真正可用。'
  })
  const gridEmptyStatePills = computed(() => {
    const pills = []
    if (hasSearchFocus.value) {
      pills.push(`搜索 · ${searchKeyword.value.trim()}`)
    }
    if (activeFilters.value.length) {
      pills.push(`${activeFilters.value.length} 条筛选`)
    }
    if (activeSorts.value.length) {
      pills.push(`${activeSorts.value.length} 条排序`)
    }
    if (groupByField.value) {
      pills.push(`分组 · ${groupedViewFieldLabel.value || '当前字段'}`)
    }
    return pills
  })
  const galleryEmptyVariant = computed(() => {
    if (!totalRecordCount.value) return 'blank'
    if (hasSearchFocus.value || activeFilters.value.length) return 'filtered'
    return 'blank'
  })
  const galleryEmptyTitle = computed(() =>
    galleryEmptyVariant.value === 'filtered' ? '当前配方下还没有可展示的卡片' : '当前画廊还没有卡片'
  )
  const galleryEmptyDescription = computed(() =>
    galleryEmptyVariant.value === 'filtered'
      ? '表里可能已有记录，只是当前搜索词或筛选条件把卡片结果全部收掉了。可以回退一层再看视觉分布。'
      : '可以先添加记录，或者给字段补充图片/附件内容，让卡片更有视觉层次。'
  )
  const galleryEmptyPills = computed(() => {
    const pills = []
    if (hasSearchFocus.value) {
      pills.push(`搜索 · ${searchKeyword.value.trim()}`)
    }
    if (activeFilters.value.length) {
      pills.push(`${activeFilters.value.length} 条筛选`)
    }
    if (!mediaFieldCount.value) {
      pills.push('媒体字段不足')
    }
    return pills
  })
  const groupedEmptyTitle = computed(() =>
    hasActiveViewRecipe.value ? '当前分组配方下还没有可见内容' : '当前分组下还没有内容'
  )
  const groupedEmptyDescription = computed(() =>
    hasActiveViewRecipe.value
      ? '分组、搜索或筛选已经把结果收得很窄了。可以调整分组字段，或先回退当前配方再继续查看。'
      : '可以先添加记录，或者切换分组字段重新查看。'
  )
  const groupedEmptyPills = computed(() => {
    const pills = []
    if (groupedViewFieldLabel.value && groupedViewFieldLabel.value !== '未设置') {
      pills.push(`分组 · ${groupedViewFieldLabel.value}`)
    }
    if (hasSearchFocus.value) {
      pills.push(`搜索 · ${searchKeyword.value.trim()}`)
    }
    if (activeFilters.value.length) {
      pills.push(`${activeFilters.value.length} 条筛选`)
    }
    return pills
  })
  const smartTableEntryTip = computed(() => {
    if (!currentTableId.value || !tableData.value) {
      return {
        title: lastActiveTableName.value
          ? `上次你停留在「${lastActiveTableName.value}」`
          : '先选一张表，或创建第一张表',
        description: lastActiveTableName.value
          ? 'Smart Table 会记住你最近打开的表格和视图；如果暂时没有自动回到原处，可以从左侧列表继续接力。'
          : '建议先创建一张表，或者从左侧选择已有表格。进入后可继续补字段、录记录，再切换成看板/画廊/表单视图。',
        pills: lastActiveTableName.value
          ? ['记住上次表格', '记住上次视图', '可继续上次进度']
          : ['先建表', '再补字段', '然后切视图'],
        primaryLabel: tables.value.length ? '打开表格列表' : '新建第一张表',
        primaryAction: tables.value.length
          ? openMobileTablePanel
          : () => (showCreateDialog.value = true),
        secondaryLabel: tables.value.length ? '新建表格' : '看一下新手提示',
        secondaryAction: tables.value.length
          ? () => {
              showCreateDialog.value = true
            }
          : openSmartTableOnboarding,
      }
    }

    return {
      title: hasSeenSmartTableFirstVisitHint.value
        ? `当前在「${currentTableLabel.value}」的 ${currentViewDescriptor.value.label}`
        : '首次进入建议先熟悉一下这个工作区',
      description: hasSeenSmartTableFirstVisitHint.value
        ? `系统会记住你上次停留的表格和视图。当前可先从 ${currentViewDescriptor.value.label} 继续录入、筛选或切换到其他视图。`
        : '建议先补 3-5 个核心字段，再录入一条示例记录；后面切换到看板、画廊或表单视图时会更容易理解这张表的工作方式。',
      pills: hasSeenSmartTableFirstVisitHint.value
        ? [
            `表格 · ${currentTableLabel.value}`,
            `视图 · ${currentViewDescriptor.value.label}`,
            '会记住上次位置',
          ]
        : ['先补字段', '再录首条记录', '系统会记住上次位置'],
      primaryLabel: canManageCurrentTable.value ? '添加记录' : '查看字段面板',
      primaryAction: canManageCurrentTable.value
        ? () => openRecordDialog()
        : () => {
            showFieldManager.value = true
          },
      secondaryLabel: canManageCurrentTable.value ? '添加字段' : '看一下新手提示',
      secondaryAction: canManageCurrentTable.value
        ? () => {
            showAddFieldDialog.value = true
          }
        : openSmartTableOnboarding,
    }
  })

  function clearViewFilters() {
    applyFilters({ filters: [], logic: 'AND' })
  }

  function clearViewSorts() {
    applySorts([])
  }

  function clearViewGrouping() {
    setGroupBy(null)
  }

  function resetViewRecipe() {
    searchKeyword.value = ''
    clearViewFilters()
    clearViewSorts()
    clearViewGrouping()
  }

  function isRecordFieldFilled(value) {
    if (value === null || value === undefined) return false
    if (typeof value === 'string') return value.trim().length > 0
    if (Array.isArray(value)) return value.length > 0
    return true
  }

  function formatRecordMetaTimestamp(value) {
    if (!value) return ''
    const date = value instanceof Date ? value : new Date(value)
    if (Number.isNaN(date.getTime())) return ''
    return new Intl.DateTimeFormat('zh-CN', {
      month: 'numeric',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    }).format(date)
  }

  const expandedRecordFilledFieldCount = computed(
    () =>
      normalizedFields.value.filter(field =>
        isRecordFieldFilled(expandedRecord.value?.data?.[field.fieldKey])
      ).length
  )
  const expandedRecordCompletionPercent = computed(() => {
    if (!normalizedFields.value.length) return 0
    return Math.round((expandedRecordFilledFieldCount.value / normalizedFields.value.length) * 100)
  })
  const expandedRecordAccentColor = computed(() =>
    expandedRecord.value ? getRecordAccentColor(expandedRecord.value) : '#3370FF'
  )
  const expandedRecordMetaItems = computed(() => {
    const items = []
    if (currentView.value?.name) {
      items.push(`视图 · ${currentView.value.name}`)
    }
    if (expandedRecord.value?.updatedAt) {
      items.push(`更新于 ${formatRecordMetaTimestamp(expandedRecord.value.updatedAt)}`)
    }
    if (expandedRecord.value?.id) {
      items.push(`记录 ID · ${String(expandedRecord.value.id).slice(-6)}`)
    }
    return items
  })
  const expandedRecordSpotlightTitle = computed(() => {
    const percent = expandedRecordCompletionPercent.value
    if (percent >= 85) return '这条记录已经具备完整的协作上下文'
    if (percent >= 55) return '记录主体已经成型，剩余信息适合继续补齐'
    if (percent > 0) return '记录已建立骨架，但仍有明显的字段空缺'
    return '这条记录还没有形成可用内容'
  })
  const expandedRecordSpotlightDescription = computed(() => {
    const pendingCount = Math.max(
      normalizedFields.value.length - expandedRecordFilledFieldCount.value,
      0
    )
    if (pendingCount === 0) {
      return '所有字段都已有内容，可以直接围绕当前记录继续编辑、分析或分享。'
    }
    return `当前还有 ${pendingCount} 个字段待补充，可优先处理必填字段和当前视图最常用的业务字段。`
  })
  const expandedRecordSummaryMetrics = computed(() => [
    {
      label: '字段覆盖',
      value: `${normalizedFields.value.length}`,
      hint: '按当前表结构读取完整字段集合',
    },
    {
      label: '已填写字段',
      value: `${expandedRecordFilledFieldCount.value}`,
      hint: '便于快速判断当前记录的信息饱满度',
    },
    {
      label: '当前模式',
      value: groupByField.value ? '分组视图' : activeFilters.value.length ? '筛选视图' : '自由视图',
      hint: groupByField.value
        ? `正在按 ${groupedViewFieldLabel.value || '字段'} 聚合浏览`
        : activeFilters.value.length
          ? `${activeFilters.value.length} 条筛选正在收敛结果`
          : '适合从详情面板返回网格继续逐行处理',
    },
  ])
  const expandedRecordContextPills = computed(() => {
    const pills = [
      { label: `${expandedRecordCompletionPercent.value}% 完整`, tone: 'active' },
      {
        label: canManageCurrentTable.value ? '可编辑' : '只读',
        tone: canManageCurrentTable.value ? 'active' : 'muted',
      },
    ]
    if (primarySortSummary.value) {
      pills.push({ label: primarySortSummary.value, tone: 'sort' })
    }
    if (groupByField.value) {
      pills.push({ label: `分组 · ${groupedViewFieldLabel.value || '当前字段'}`, tone: 'group' })
    }
    if (activeFilters.value.length) {
      pills.push({ label: `${activeFilters.value.length} 条筛选`, tone: 'filter' })
    }
    return pills
  })
  const expandedRecordSections = computed(() => {
    const sectionMap = {
      core: {
        key: 'core',
        title: '核心信息',
        description: '主字段与必填字段优先展示，适合快速识别记录主题和关键信息。',
        fields: [],
      },
      filled: {
        key: 'filled',
        title: '已填写内容',
        description: '这些字段已经包含业务内容，可继续比对、引用或补充上下文。',
        fields: [],
      },
      pending: {
        key: 'pending',
        title: '待补充字段',
        description: '这些字段还没有值，适合在下一轮录入或自动化中优先补齐。',
        fields: [],
      },
    }

    normalizedFields.value.forEach(field => {
      if (!field) return
      const value = expandedRecord.value?.data?.[field.fieldKey]
      const filled = isRecordFieldFilled(value)
      if (field.id === primaryFieldId.value || field.required) {
        sectionMap.core.fields.push(field)
        return
      }
      sectionMap[filled ? 'filled' : 'pending'].fields.push(field)
    })

    return Object.values(sectionMap).filter(section => section.fields.length > 0)
  })

  const hasBlockingOverlay = computed(
    () =>
      showMobileTablePanel.value ||
      showToolbarMoreSheet.value ||
      (showFieldManager.value && isMobileWorkbench.value) ||
      Boolean(expandedRecord.value) ||
      showEditFieldDialog.value ||
      showCardPreviewConfig.value ||
      showEditTableDialog.value ||
      showCreateDialog.value ||
      showAddFieldDialog.value ||
      showRecordDialog.value ||
      showFilterPanel.value ||
      showSortPanel.value ||
      showGroupPanel.value ||
      showCondFormatPanel.value ||
      showAutomationPanel.value ||
      showAiInsightPanel.value ||
      showColorPicker.value
  )

  let restoreScrollLock = null

  function setBodyScrollLock(locked) {
    if (typeof document === 'undefined') return

    const body = document.body
    const html = document.documentElement

    if (locked) {
      if (restoreScrollLock) return
      restoreScrollLock = {
        bodyOverflow: body.style.overflow,
        bodyTouchAction: body.style.touchAction,
        bodyOverscrollBehavior: body.style.overscrollBehavior,
        htmlOverflow: html.style.overflow,
        htmlOverscrollBehavior: html.style.overscrollBehavior,
      }
      body.style.overflow = 'hidden'
      body.style.touchAction = 'none'
      body.style.overscrollBehavior = 'none'
      html.style.overflow = 'hidden'
      html.style.overscrollBehavior = 'none'
      return
    }

    if (!restoreScrollLock) return

    body.style.overflow = restoreScrollLock.bodyOverflow
    body.style.touchAction = restoreScrollLock.bodyTouchAction
    body.style.overscrollBehavior = restoreScrollLock.bodyOverscrollBehavior
    html.style.overflow = restoreScrollLock.htmlOverflow
    html.style.overscrollBehavior = restoreScrollLock.htmlOverscrollBehavior
    restoreScrollLock = null
  }

  watch(
    hasBlockingOverlay,
    locked => {
      setBodyScrollLock(Boolean(locked))
    },
    { immediate: true }
  )

  const sharing = useSmartTableSharing(currentTableId, canManageCurrentTable, ensureCanManageAction)
  const {
    showShareDialog,
    tableMembers,
    inviteCandidates,
    inviteKeyword,
    memberLoading,
    inviteLoading,
    loadInviteCandidates,
    openShareDialog,
    handleInviteMember,
    handleRemoveMember,
  } = sharing

  function exportData() {
    _exportData(tableData.value, filteredGridData.value)
  }

  function getRecordAccentColor(record) {
    return _getRecordAccentColor(record, tableData.value)
  }

  const resolvedKanbanGroupField = computed(() =>
    resolveGroupField(tableData.value?.fields, currentView.value?.config?.groupBy, {
      requireOptions: true,
    })
  )

  const kanbanOptions = computed(() => {
    return resolvedKanbanGroupField.value?.options?.options || []
  })
  const defaultKanbanOptionId = computed(() => {
    const firstOption = kanbanOptions.value[0]
    return firstOption?.id ?? null
  })

  function resolveKanbanOptionId(rawValue) {
    const options = kanbanOptions.value
    if (!Array.isArray(options) || options.length === 0) return null

    const findByCandidate = candidate => {
      const normalizedCandidate = String(candidate ?? '').trim()
      if (!normalizedCandidate) return null
      return (
        options.find(option =>
          [option?.id, option?.value, option?.name, option?.label].some(
            key => String(key ?? '').trim() === normalizedCandidate
          )
        ) || null
      )
    }

    if (rawValue === null || rawValue === undefined || rawValue === '') {
      return defaultKanbanOptionId.value
    }

    if (Array.isArray(rawValue)) {
      const matchedFromArray = rawValue.map(findByCandidate).find(Boolean)
      return matchedFromArray?.id ?? defaultKanbanOptionId.value
    }

    if (typeof rawValue === 'object') {
      const matchedFromObject =
        findByCandidate(rawValue.id) ||
        findByCandidate(rawValue.value) ||
        findByCandidate(rawValue.name) ||
        findByCandidate(rawValue.label)
      return matchedFromObject?.id ?? defaultKanbanOptionId.value
    }

    return findByCandidate(rawValue)?.id ?? defaultKanbanOptionId.value
  }

  const normalizedFields = computed(() => tableData.value?.fields || [])
  function supportsViewGrouping(viewType) {
    return ['kanban', 'grouped'].includes(viewType)
  }

  function resolveConfigurableGroupField(view = currentView.value) {
    if (!supportsViewGrouping(view?.viewType)) return ''

    return (
      resolveGroupField(
        tableData.value?.fields,
        view?.config?.groupBy || (view?.viewType === 'grouped' ? groupedViewField.value : null),
        {
          requireOptions: view?.viewType === 'kanban',
        }
      )?.fieldKey || ''
    )
  }

  const currentViewSupportsConfigurableGrouping = computed(() =>
    supportsViewGrouping(currentView.value?.viewType)
  )

  const GRID_COLUMN_MIN_WIDTH = 72
  const GRID_COLUMN_MAX_WIDTH = 1400

  function resolveGridColumnWidth(field, sampleRecords = [], fieldIndex = 0) {
    if (field?.isSequence || field?.fieldKey === '__sequence__') {
      return GRID_COLUMN_MIN_WIDTH
    }

    const rawWidth = Number(field?.width || 0)
    if (rawWidth > 0 && rawWidth !== 150) {
      return Math.max(GRID_COLUMN_MIN_WIDTH, Math.min(rawWidth, GRID_COLUMN_MAX_WIDTH))
    }

    const fieldType = String(field?.fieldType || field?.type || 'text').toLowerCase()
    const fieldName = String(field?.name || field?.label || '').toLowerCase()
    const headerWidth = Math.min(
      Math.max(estimateCanvasTextWidth(field?.name || field?.label || '') + 52, 112),
      260
    )
    const contentWidth = sampleRecords.slice(0, 8).reduce((maxWidth, record) => {
      const textWidth = estimateCanvasTextWidth(extractGridFieldValue(record, field, fieldIndex))
      return Math.max(maxWidth, Math.min(textWidth + 28, 260))
    }, 0)
    let preferredWidth = 150

    if (
      ['checkbox', 'boolean', 'switch', 'toggle'].includes(fieldType) ||
      /^(状态|优先级|类型|标签|分类)$/.test(field?.name || '')
    ) {
      preferredWidth = 118
    } else if (
      ['number', 'currency', 'percent', 'rating', 'progress'].includes(fieldType) ||
      /^(数量|金额|进度|评分|预计工时)$/.test(field?.name || '')
    ) {
      preferredWidth = 116
    } else if (['date', 'datetime', 'time'].includes(fieldType) || /日期|时间/.test(fieldName)) {
      preferredWidth = 142
    } else if (
      ['user', 'member', 'assignee'].includes(fieldType) ||
      /负责人|成员|owner/.test(fieldName)
    ) {
      preferredWidth = 136
    } else if (
      ['select', 'single_select', 'multi_select', 'multiselect', 'singleselect'].includes(fieldType)
    ) {
      preferredWidth = 132
    } else if (/标题|名称|name|title/.test(fieldName)) {
      preferredWidth = 180
    } else if (/描述|说明|项目|project/.test(fieldName)) {
      preferredWidth = 190
    }

    return Math.max(preferredWidth, headerWidth, contentWidth || 0)
  }
  const currentViewGroupableFields = computed(() => {
    if (!currentViewSupportsConfigurableGrouping.value) return []

    return normalizedFields.value.filter(field => {
      if (!field?.fieldKey) return false
      if (currentView.value?.viewType !== 'kanban') return true
      return Array.isArray(field.options?.options) && field.options.options.length > 0
    })
  })
  const currentViewGroupFieldLabel = computed(() =>
    currentView.value?.viewType === 'kanban' ? '泳道字段' : '分组字段'
  )
  const currentViewGroupFieldHint = computed(() =>
    currentView.value?.viewType === 'kanban'
      ? '选择带选项的字段，决定看板列结构、拖拽落点与流程列。'
      : '选择聚合字段，决定分组视图按什么维度折叠成区块。'
  )
  const currentViewSelectedGroupField = computed(
    () =>
      currentViewGroupableFields.value.find(
        field => field.fieldKey === cardPreviewConfigForm.groupBy
      ) || null
  )
  const currentViewGroupFieldMetricHint = computed(() =>
    currentView.value?.viewType === 'kanban'
      ? '直接影响每条记录会进入哪一列'
      : '直接影响每条记录会归入哪个聚合区块'
  )
  const kanbanRecordsByOption = computed(() => {
    const bucketMap = {}
    const groupField = resolvedKanbanGroupField.value?.fieldKey

    for (const option of kanbanOptions.value) {
      bucketMap[option.id] = []
    }

    if (!groupField) return bucketMap

    for (const record of filteredRecords.value || []) {
      const optionId = resolveKanbanOptionId(record?.data?.[groupField])
      if (!optionId) continue
      if (!bucketMap[optionId]) bucketMap[optionId] = []
      bucketMap[optionId].push(record)
    }

    return bucketMap
  })
  const fieldPanelSummary = computed(() => buildFieldPanelSummary(normalizedFields.value))
  const fieldPanelSearchKeyword = computed(() => fieldPanelSearch.value.trim().toLowerCase())
  const primaryFieldId = computed(() => {
    const explicitPrimaryField = normalizedFields.value.find(
      field => field?.fieldKey === 'field_title'
    )
    return explicitPrimaryField?.id || normalizedFields.value[0]?.id || null
  })

  function resolveFieldSectionKey(field) {
    if (!field) return 'general'
    if (field.id === primaryFieldId.value) return 'primary'
    if (field.required) return 'required'
    if (['select', 'multi_select', 'formula'].includes(field.fieldType)) return 'dynamic'
    return 'general'
  }

  function fieldMatchesPanelSearch(field, keyword) {
    if (!keyword) return true
    const optionLabels = Array.isArray(field?.options?.options)
      ? field.options.options.map(option => `${option?.label || option?.value || ''}`)
      : []
    const haystack = [field?.name, field?.fieldKey, field?.fieldType, ...optionLabels]
      .filter(Boolean)
      .join(' ')
      .toLowerCase()

    return haystack.includes(keyword)
  }

  function hasCardPreviewValue(value) {
    if (Array.isArray(value)) return value.length > 0
    return value !== null && value !== undefined && value !== ''
  }

  function getRecordPreviewFields(record, excludedFieldKeys = [], limit = 3) {
    const excludedKeys = new Set(['field_title', ...excludedFieldKeys.filter(Boolean)])

    return normalizedFields.value
      .filter(field => !excludedKeys.has(field?.fieldKey))
      .filter(field => hasCardPreviewValue(record?.data?.[field.fieldKey]))
      .slice(0, limit)
  }

  function resolveCardPreviewLimit(viewType) {
    if (
      currentView.value?.viewType === viewType &&
      Number.isFinite(Number(currentView.value?.config?.previewLimit))
    ) {
      return Math.max(1, Number(currentView.value.config.previewLimit))
    }

    return 3
  }

  function resolveCardPreviewFieldKeys(viewType) {
    if (currentView.value?.viewType !== viewType) return []

    return Array.isArray(currentView.value?.config?.previewFieldKeys)
      ? currentView.value.config.previewFieldKeys.filter(Boolean)
      : []
  }

  function getCardPreviewConfig(viewType, overrides = {}) {
    const previewLimit = Number.isFinite(Number(overrides.limit))
      ? Math.max(1, Number(overrides.limit))
      : resolveCardPreviewLimit(viewType)
    const previewFieldKeys = Array.isArray(overrides.previewFieldKeys)
      ? overrides.previewFieldKeys.filter(Boolean)
      : resolveCardPreviewFieldKeys(viewType)
    const groupingFieldKey = Object.prototype.hasOwnProperty.call(overrides, 'groupBy')
      ? overrides.groupBy
      : null

    switch (viewType) {
      case 'kanban':
        return {
          excludedFieldKeys: [groupingFieldKey || resolvedKanbanGroupField.value?.fieldKey],
          limit: previewLimit,
          previewFieldKeys,
        }
      case 'grouped':
        return {
          excludedFieldKeys: [groupingFieldKey || groupedViewField.value],
          limit: previewLimit,
          previewFieldKeys,
        }
      case 'gallery':
      default:
        return {
          excludedFieldKeys: [],
          limit: previewLimit,
          previewFieldKeys,
        }
    }
  }

  function createCardPreview(record, viewType, previewConfig = getCardPreviewConfig(viewType)) {
    const { excludedFieldKeys, limit, previewFieldKeys } = previewConfig
    const explicitPreviewFieldSet = new Set(previewFieldKeys)
    const fields = previewFieldKeys.length
      ? normalizedFields.value
          .filter(field => explicitPreviewFieldSet.has(field?.fieldKey))
          .filter(field => hasCardPreviewValue(record?.data?.[field.fieldKey]))
          .slice(0, limit)
      : getRecordPreviewFields(record, excludedFieldKeys, limit)

    return {
      record,
      fields,
    }
  }

  function createCardPreviewCollection(
    records,
    viewType,
    previewConfig = getCardPreviewConfig(viewType)
  ) {
    return (records || []).map(record => createCardPreview(record, viewType, previewConfig))
  }

  const kanbanPreviewRecordsByOption = computed(() => {
    const previewConfig = getCardPreviewConfig('kanban')
    const previewMap = {}

    for (const option of kanbanOptions.value) {
      previewMap[option.id] = createCardPreviewCollection(
        kanbanRecordsByOption.value[option.id] || [],
        'kanban',
        previewConfig
      )
    }

    return previewMap
  })
  const galleryCardPreviews = computed(() =>
    createCardPreviewCollection(filteredRecords.value, 'gallery')
  )
  const groupedPreviewRecords = computed(() => {
    const previewConfig = getCardPreviewConfig('grouped')

    return groupedRecords.value.map(group => ({
      ...group,
      previews: createCardPreviewCollection(group.records, 'grouped', previewConfig),
    }))
  })

  const cardPreviewSchema = computed(() => {
    const descriptors = {}

    for (const viewType of ['kanban', 'gallery', 'grouped']) {
      const { excludedFieldKeys, limit, previewFieldKeys } = getCardPreviewConfig(viewType)
      const explicitPreviewFieldSet = new Set(previewFieldKeys)
      const candidateFields = previewFieldKeys.length
        ? normalizedFields.value.filter(field => explicitPreviewFieldSet.has(field?.fieldKey))
        : normalizedFields.value.filter(
            field =>
              !new Set(['field_title', ...excludedFieldKeys.filter(Boolean)]).has(field?.fieldKey)
          )

      descriptors[viewType] = candidateFields.slice(0, limit)
    }

    return descriptors
  })
  const currentCardPreviewFields = computed(() => {
    const viewType = currentView.value?.viewType
    if (!viewType || !cardPreviewSchema.value[viewType]) return []
    return cardPreviewSchema.value[viewType]
  })
  const currentCardPreviewSummary = computed(() => {
    if (!['kanban', 'gallery', 'grouped'].includes(currentView.value?.viewType)) return ''

    if (!currentCardPreviewFields.value.length) {
      return '仅按记录值动态补充预览'
    }

    return currentCardPreviewFields.value.map(field => field.name).join(' · ')
  })
  function supportsCardPreview(viewType) {
    return ['kanban', 'gallery', 'grouped'].includes(viewType)
  }

  const currentViewSupportsCardPreview = computed(() =>
    supportsCardPreview(currentView.value?.viewType)
  )
  const currentCardPreviewExcludedFieldKeys = computed(() =>
    currentViewSupportsCardPreview.value
      ? getCardPreviewConfig(currentView.value.viewType, {
          groupBy:
            showCardPreviewConfig.value && currentViewSupportsConfigurableGrouping.value
              ? cardPreviewConfigForm.groupBy
              : undefined,
        }).excludedFieldKeys.filter(Boolean)
      : []
  )
  const cardPreviewSelectableFields = computed(() => {
    const excludedFieldKeys = new Set(['field_title', ...currentCardPreviewExcludedFieldKeys.value])

    return normalizedFields.value.filter(field => !excludedFieldKeys.has(field?.fieldKey))
  })
  const cardPreviewConfigSelectedFields = computed(() => {
    const selectedFieldKeySet = new Set(cardPreviewConfigForm.fieldKeys)

    return cardPreviewSelectableFields.value.filter(field =>
      selectedFieldKeySet.has(field.fieldKey)
    )
  })
  const cardPreviewConfigSummary = computed(() => {
    if (!cardPreviewConfigSelectedFields.value.length) {
      return '保存后会按记录内容动态补充预览'
    }

    return cardPreviewConfigSelectedFields.value.map(field => field.name).join(' · ')
  })

  function isGroupCollapsed(groupKey) {
    return collapsedGroups.value.has(groupKey)
  }

  function toggleGroupCollapse(groupKey) {
    const nextCollapsedGroups = new Set(collapsedGroups.value)

    if (nextCollapsedGroups.has(groupKey)) {
      nextCollapsedGroups.delete(groupKey)
    } else {
      nextCollapsedGroups.add(groupKey)
    }

    collapsedGroups.value = nextCollapsedGroups
  }

  function openCardPreviewConfig(targetView = currentView.value) {
    if (!supportsCardPreview(targetView?.viewType)) return
    if (!ensureCanManageAction('仅创建人可配置当前视图')) return

    if (targetView?.id && currentViewId.value !== targetView.id) {
      currentViewId.value = targetView.id
    }

    const viewType = targetView?.viewType || currentView.value?.viewType
    const config = targetView?.config || currentView.value?.config || {}
    const limit = Number.isFinite(Number(config.previewLimit))
      ? Math.max(1, Number(config.previewLimit))
      : getCardPreviewConfig(viewType).limit
    const previewFieldKeys = Array.isArray(config.previewFieldKeys)
      ? config.previewFieldKeys.filter(Boolean)
      : []
    const allowedFieldKeys = new Set(
      normalizedFields.value
        .filter(field => {
          const excludedFieldKeys = new Set([
            'field_title',
            ...getCardPreviewConfig(viewType, {
              groupBy: supportsViewGrouping(viewType)
                ? resolveConfigurableGroupField(targetView)
                : '',
            }).excludedFieldKeys.filter(Boolean),
          ])

          return !excludedFieldKeys.has(field?.fieldKey)
        })
        .map(field => field.fieldKey)
    )

    cardPreviewConfigForm.groupBy = supportsViewGrouping(viewType)
      ? resolveConfigurableGroupField(targetView)
      : ''
    cardPreviewConfigForm.limit = limit
    cardPreviewConfigForm.fieldKeys = previewFieldKeys.filter(fieldKey =>
      allowedFieldKeys.has(fieldKey)
    )
    showCardPreviewConfig.value = true
  }

  function toggleCardPreviewField(fieldKey) {
    if (cardPreviewConfigForm.fieldKeys.includes(fieldKey)) {
      cardPreviewConfigForm.fieldKeys = cardPreviewConfigForm.fieldKeys.filter(
        currentFieldKey => currentFieldKey !== fieldKey
      )
      return
    }

    cardPreviewConfigForm.fieldKeys = [...cardPreviewConfigForm.fieldKeys, fieldKey]
  }

  function resetCardPreviewFieldSelection() {
    cardPreviewConfigForm.fieldKeys = []
  }

  async function persistCurrentViewConfig(nextConfig) {
    if (!currentTableId.value || !currentView.value?.id) return false

    const viewId = currentView.value.id
    await updateTableView(currentTableId.value, viewId, {
      config: nextConfig,
    })

    const targetView = tableData.value?.views?.find(view => view.id === viewId)
    if (targetView) {
      targetView.config = nextConfig
    }

    return true
  }

  async function toggleFieldVisibility(fieldKey) {
    if (!currentView.value?.id) return

    const nextHiddenFieldKeys = hiddenFieldKeySet.value.has(fieldKey)
      ? hiddenFieldKeys.value.filter(currentFieldKey => currentFieldKey !== fieldKey)
      : [...hiddenFieldKeys.value, fieldKey]

    const nextConfig = {
      ...(currentView.value?.config || {}),
      hiddenFieldKeys: nextHiddenFieldKeys,
    }

    try {
      await persistCurrentViewConfig(nextConfig)
    } catch (error) {
      console.error('保存隐藏字段配置失败:', error)
    }
  }

  async function handleGroupedViewFieldChange(fieldKey) {
    const previousFieldKey = groupedViewField.value
    const resolvedFieldKey = resolveGroupField(tableData.value?.fields, fieldKey)?.fieldKey || null

    if (previousFieldKey === resolvedFieldKey) return

    groupedViewField.value = resolvedFieldKey

    if (
      currentView.value?.viewType !== 'grouped' ||
      !currentTableId.value ||
      !currentView.value?.id
    ) {
      return
    }

    const nextConfig = {
      ...(currentView.value.config || {}),
    }
    if (resolvedFieldKey) {
      nextConfig.groupBy = resolvedFieldKey
    } else {
      delete nextConfig.groupBy
    }

    try {
      await persistCurrentViewConfig(nextConfig)
    } catch (error) {
      groupedViewField.value = previousFieldKey
      console.error('保存分组视图字段失败:', error)
    }
  }

  async function saveCardPreviewConfig() {
    if (!currentViewSupportsCardPreview.value) return
    if (!ensureCanManageAction('仅创建人可配置当前视图')) return
    if (!currentTableId.value || !currentView.value?.id) return

    const nextGroupField = currentViewSupportsConfigurableGrouping.value
      ? resolveConfigurableGroupField({
          ...currentView.value,
          config: {
            ...(currentView.value.config || {}),
            groupBy: cardPreviewConfigForm.groupBy,
          },
        })
      : ''
    const nextConfig = {
      ...(currentView.value.config || {}),
      previewLimit: Number(cardPreviewConfigForm.limit) || 3,
      previewFieldKeys: [...cardPreviewConfigForm.fieldKeys],
    }
    if (currentViewSupportsConfigurableGrouping.value) {
      if (nextGroupField) {
        nextConfig.groupBy = nextGroupField
      } else {
        delete nextConfig.groupBy
      }
    }

    savingCardPreviewConfig.value = true
    try {
      await persistCurrentViewConfig(nextConfig)
      if (currentView.value?.viewType === 'grouped') {
        groupedViewField.value = nextGroupField || null
      }
      showCardPreviewConfig.value = false
    } catch (error) {
      console.error('保存视图配置失败:', error)
    } finally {
      savingCardPreviewConfig.value = false
    }
  }

  watch(
    () => ({
      visible: showCardPreviewConfig.value,
      groupBy: cardPreviewConfigForm.groupBy,
      selectableFieldKeys: cardPreviewSelectableFields.value.map(field => field.fieldKey).join('|'),
    }),
    ({ visible }) => {
      if (!visible) return

      const allowedFieldKeySet = new Set(
        cardPreviewSelectableFields.value.map(field => field.fieldKey)
      )
      cardPreviewConfigForm.fieldKeys = cardPreviewConfigForm.fieldKeys.filter(fieldKey =>
        allowedFieldKeySet.has(fieldKey)
      )
    }
  )

  const groupedFieldSections = computed(() => {
    const sectionMap = {
      primary: {
        key: 'primary',
        title: '主字段',
        description: '用于记录标题和主识别信息，优先决定这条记录如何被感知。',
        fields: [],
      },
      required: {
        key: 'required',
        title: '必填字段',
        description: '用于关键数据约束，建议优先保证这些字段的录入完整度。',
        fields: [],
      },
      dynamic: {
        key: 'dynamic',
        title: '选项与公式',
        description: '包含选项型和公式型字段，适合承载状态、枚举和自动计算。',
        fields: [],
      },
      general: {
        key: 'general',
        title: '普通字段',
        description: '其余常规展示与录入字段，保持当前表结构的完整性。',
        fields: [],
      },
    }

    normalizedFields.value.forEach(field => {
      if (!field) return

      if (!fieldMatchesPanelSearch(field, fieldPanelSearchKeyword.value)) return

      sectionMap[resolveFieldSectionKey(field)].fields.push(field)
    })

    return Object.values(sectionMap).filter(section => section.fields.length > 0)
  })
  const fieldPanelVisibleCount = computed(() =>
    groupedFieldSections.value.reduce((total, section) => total + section.fields.length, 0)
  )
  const focusedField = computed(
    () => normalizedFields.value.find(field => field?.id === focusedFieldId.value) || null
  )
  const fieldPanelFocusDescription = computed(() => {
    if (!focusedField.value) {
      return '从表头或字段卡片中聚焦一个字段后，这里会前置它的类型、筛选、排序和结构动作。'
    }

    const fragments = []
    const sortDirection = getFieldSortDirection(focusedField.value.fieldKey)
    const filterLabel = getFieldFilterLabel(focusedField.value.fieldKey)

    if (sortDirection) {
      fragments.push(sortDirection === 'desc' ? '当前按降序浏览' : '当前按升序浏览')
    }
    if (filterLabel) {
      fragments.push(`已应用${filterLabel}`)
    }
    if (groupByField.value === focusedField.value.fieldKey) {
      fragments.push('该字段正作为分组依据')
    }

    return fragments.length
      ? `${getFieldTypeLabel(focusedField.value.fieldType)}字段，${fragments.join('，')}。`
      : `${getFieldTypeLabel(focusedField.value.fieldType)}字段，当前还没有叠加排序、筛选或分组规则。`
  })
  const fieldPanelFocusPills = computed(() => {
    if (!focusedField.value) {
      return [
        { label: `${fieldPanelSummary.value.total} 个字段待整理`, tone: 'neutral' },
        { label: `${fieldPanelSummary.value.requiredCount} 个必填`, tone: 'focus' },
      ]
    }

    const pills = [
      { label: `宽度 ${focusedField.value.width || 150}px`, tone: 'neutral' },
      { label: getFieldTypeLabel(focusedField.value.fieldType), tone: 'focus' },
    ]

    if (focusedField.value.required) {
      pills.push({ label: '必填字段', tone: 'warn' })
    }
    if (focusedField.value.options?.options?.length) {
      pills.push({
        label: `${focusedField.value.options.options.length} 个选项`,
        tone: 'neutral',
      })
    }
    if (getFieldSortDirection(focusedField.value.fieldKey)) {
      pills.push({
        label: getFieldSortDirection(focusedField.value.fieldKey) === 'desc' ? '降序中' : '升序中',
        tone: 'sort',
      })
    }
    if (getFieldFilterOperator(focusedField.value.fieldKey)) {
      pills.push({ label: getFieldFilterLabel(focusedField.value.fieldKey), tone: 'filter' })
    }
    if (groupByField.value === focusedField.value.fieldKey) {
      pills.push({ label: '当前分组字段', tone: 'group' })
    }

    return pills
  })
  const fieldPanelStatePills = computed(() => {
    const pills = [{ label: `${fieldPanelVisibleCount.value} 个可见字段`, tone: 'neutral' }]

    if (activeFilters.value.length) {
      pills.push({ label: `${activeFilters.value.length} 条筛选`, tone: 'filter' })
    }
    if (activeSorts.value.length) {
      pills.push({ label: `${activeSorts.value.length} 条排序`, tone: 'sort' })
    }
    if (groupByField.value) {
      pills.push({ label: `分组 · ${groupedViewFieldLabel.value || '当前字段'}`, tone: 'group' })
    }
    if (focusedField.value?.name) {
      pills.push({ label: `聚焦字段 · ${focusedField.value.name}`, tone: 'focus' })
    }
    if (!activeFilters.value.length && !activeSorts.value.length && !groupByField.value) {
      pills.push({ label: '自由视图', tone: 'idle' })
    }

    return pills
  })

  function isFieldSectionCollapsed(sectionKey) {
    return !fieldPanelSearchKeyword.value && collapsedFieldSectionKeys.value.includes(sectionKey)
  }

  function toggleFieldSection(sectionKey) {
    if (fieldPanelSearchKeyword.value) return
    collapsedFieldSectionKeys.value = collapsedFieldSectionKeys.value.includes(sectionKey)
      ? collapsedFieldSectionKeys.value.filter(key => key !== sectionKey)
      : [...collapsedFieldSectionKeys.value, sectionKey]
  }

  // ==================== 方法 ====================

  const setRowHeight = height => {
    rowHeight.value = height
    localStorage.setItem('smartTableRowHeight', height)
  }

  function handleConditionalFormatsApply(rules) {
    conditionalFormats.value = Array.isArray(rules) ? rules.map(rule => ({ ...rule })) : []
  }

  function activateView(viewId, event) {
    if (event?.target?.tagName === 'INPUT') return
    currentViewId.value = viewId
    const storageKey = getTableViewStorageKey(currentTableId.value)
    if (storageKey && viewId) {
      localStorage.setItem(storageKey, String(viewId))
    }
  }

  function dismissSmartTableEntryTip() {
    showSmartTableEntryTip.value = false
    localStorage.setItem(SMART_TABLE_ENTRY_TIP_DISMISSED_KEY, '1')
  }

  function openSmartTableOnboarding() {
    showSmartTableEntryTip.value = true
    armOnboardingAutoStart()
    writeOnboardingFlowContext({
      smartTableHint: true,
      smartTableRoute: '/smart-tables',
    })
    window.emitter?.emit('onboarding:start-main')
  }

  function handleShowDataSyncPanel() {
    if (!activePanelTableId.value) {
      window.$toast?.error?.('当前表格未加载完成，请稍后重试')
      return
    }
    showDataSyncPanel.value = true
  }

  function closeTransientOverlays() {
    contextMenu.show = false
    showAddViewMenu.value = false
    showColorPicker.value = false
    showFieldManager.value = false
    showGroupPanel.value = false
    showFilterPanel.value = false
    showSortPanel.value = false
    showCondFormatPanel.value = false
    showMobileTablePanel.value = false
    showToolbarMoreSheet.value = false
    focusedFieldId.value = null
  }

  function syncMobileWorkbenchState() {
    isMobileWorkbench.value = window.innerWidth < 1024
    if (!isMobileWorkbench.value) {
      showMobileTablePanel.value = false
      showToolbarMoreSheet.value = false
    }
  }

  function toggleDesktopSidebarCollapse() {
    isDesktopSidebarCollapsed.value = !isDesktopSidebarCollapsed.value
    localStorage.setItem(
      SMART_TABLE_SIDEBAR_COLLAPSED_KEY,
      isDesktopSidebarCollapsed.value ? '1' : '0'
    )
  }

  function openDesktopSidebar() {
    if (!isDesktopSidebarCollapsed.value) return
    isDesktopSidebarCollapsed.value = false
    localStorage.setItem(SMART_TABLE_SIDEBAR_COLLAPSED_KEY, '0')
  }

  function openMobileTablePanel() {
    if (!isMobileWorkbench.value) return
    showMobileTablePanel.value = true
  }

  function closeMobileTablePanel() {
    showMobileTablePanel.value = false
  }

  function openCreateTableFromMobile() {
    showCreateDialog.value = true
    showMobileTablePanel.value = false
  }

  function handleMobileTableSelect(tableId) {
    selectTable(tableId, { fromMobile: true })
  }

  // --- 表格列表 ---
  async function loadTables() {
    listLoading.value = true
    try {
      const res = await getSmartTables()
      tables.value = res || []
      const hasCurrent = tables.value.some(item => String(item.id) === String(currentTableId.value))
      const hasLastActive = tables.value.some(
        item => String(item.id) === String(lastActiveTableId.value)
      )
      if (tables.value.length > 0) {
        if (!currentTableId.value || !hasCurrent) {
          const targetId = hasLastActive ? lastActiveTableId.value : tables.value[0].id
          await selectTable(targetId, { force: true })
        } else if (!tableData.value) {
          await selectTable(currentTableId.value, { force: true })
        }
      }
      if (!tables.value.length) {
        currentTableId.value = null
        tableData.value = null
        currentViewId.value = null
      }
    } catch (error) {
      console.error('加载表格列表失败:', error)
    } finally {
      listLoading.value = false
    }
  }

  async function selectTable(tableId, options = {}) {
    const { force = false, fromMobile = false } = options
    if (!force && currentTableId.value === tableId && !detailLoading.value) {
      if (fromMobile) {
        showMobileTablePanel.value = false
      }
      return
    }
    const prevTableId = currentTableId.value
    const prevTableData = tableData.value
    const prevViewId = currentViewId.value
    currentTableId.value = tableId
    lastActiveTableId.value = tableId
    localStorage.setItem(SMART_TABLE_LAST_ID_KEY, String(tableId))
    showSmartTableEntryTip.value = true
    localStorage.removeItem(SMART_TABLE_ENTRY_TIP_DISMISSED_KEY)
    detailLoading.value = true
    selectedRecords.value = []
    selectAll.value = false
    editingCell.value = null
    try {
      const res = await getSmartTable(tableId)
      tableData.value = res
      const index = tables.value.findIndex(item => item.id === tableId)
      if (index >= 0 && res?.table) {
        tables.value[index] = {
          ...tables.value[index],
          ...res.table,
          permissionRole: res.permissionRole ?? res.table.permissionRole,
          canManage: res.canManage ?? res.table.canManage,
          recordCount: res.recordCount ?? tables.value[index].recordCount,
        }
      }
      if (tableData.value?.views?.length > 0) {
        const storageKey = getTableViewStorageKey(tableId)
        const storedViewId = storageKey ? localStorage.getItem(storageKey) : null
        const matchedView = storedViewId
          ? tableData.value.views.find(view => String(view.id) === String(storedViewId))
          : null
        currentViewId.value = matchedView ? matchedView.id : tableData.value.views[0].id
      }
      if (!hasSeenSmartTableFirstVisitHint.value) {
        hasSeenSmartTableFirstVisitHint.value = true
        localStorage.setItem(SMART_TABLE_FIRST_VISIT_HINT_KEY, '1')
      }
    } catch (error) {
      console.error('加载表格数据失败:', error)
      const prevLoadedId = Number(prevTableData?.table?.id)
      if (Number.isFinite(prevLoadedId) && prevLoadedId > 0) {
        currentTableId.value = prevTableId
        tableData.value = prevTableData
        currentViewId.value = prevViewId
        lastActiveTableId.value = prevTableId
        if (prevTableId !== null && prevTableId !== undefined) {
          localStorage.setItem(SMART_TABLE_LAST_ID_KEY, String(prevTableId))
        }
      } else {
        currentTableId.value = null
        tableData.value = null
        currentViewId.value = null
      }
    } finally {
      detailLoading.value = false
      if (fromMobile) {
        showMobileTablePanel.value = false
      }
    }
  }

  async function handleCreateTable(data) {
    try {
      const res = await createSmartTable(data)
      tables.value.unshift(res)
      await selectTable(res.id, { force: true, fromMobile: true })
      showMobileTablePanel.value = false
      showCreateDialog.value = false
    } catch (error) {
      console.error('创建表格失败:', error)
    }
  }

  async function handleCreateFromTemplate({ templateId, name }) {
    try {
      const res = await createTableFromTemplate(templateId, name ? { name } : {})
      tables.value.unshift(res)
      await selectTable(res.id, { force: true, fromMobile: true })
      showMobileTablePanel.value = false
      showCreateDialog.value = false
    } catch (error) {
      console.error('从模板创建表格失败:', error)
    }
  }

  // --- 表格管理 ---
  function openTableContextMenu(e, table) {
    if (!table?.canManage) return
    contextMenu.x = e.clientX
    contextMenu.y = e.clientY
    contextMenu.items = [
      { label: '编辑表格', icon: 'icon-edit', action: () => startEditTable(table) },
      {
        label: '共享成员',
        icon: 'icon-user',
        action: () => {
          if (currentTableId.value !== table.id) {
            selectTable(table.id, { force: true }).then(() => openShareDialog())
            return
          }
          openShareDialog()
        },
      },
      {
        label: '删除表格',
        icon: 'icon-delete',
        danger: true,
        action: () => handleDeleteTable(table),
      },
    ]
    contextMenu.show = true
  }

  function startEditTable(table) {
    if (!table?.canManage && !ensureCanManageAction('仅创建人可编辑表格')) return
    editTableForm.id = table.id
    editTableForm.name = table.name
    editTableForm.description = table.description || ''
    showEditTableDialog.value = true
  }

  async function saveEditTable() {
    if (!editTableForm.name || !ensureCanManageAction('仅创建人可编辑表格')) return
    try {
      await updateSmartTable(editTableForm.id, {
        name: editTableForm.name,
        description: editTableForm.description,
      })
      showEditTableDialog.value = false
      // 更新左侧列表
      const t = tables.value.find(t => t.id === editTableForm.id)
      if (t) {
        t.name = editTableForm.name
        t.description = editTableForm.description
      }
      if (tableData.value?.table?.id === editTableForm.id) {
        tableData.value.table.name = editTableForm.name
        tableData.value.table.description = editTableForm.description
      }
    } catch (error) {
      console.error('更新表格失败:', error)
    }
  }

  async function handleDeleteTable(table) {
    if (!ensureCanManageAction('仅创建人可删除表格')) return
    if (!confirm(`确定删除表格「${table.name}」？所有数据将被清除。`)) return
    const wasCurrent = String(currentTableId.value) === String(table.id)
    const tableIndex = tables.value.findIndex(item => String(item.id) === String(table.id))
    const fallbackId = wasCurrent
      ? tables.value.find((t, index) => index !== tableIndex && String(t.id) !== String(table.id))
          ?.id
      : null
    try {
      await deleteSmartTable(table.id)
      tables.value = tables.value.filter(t => t.id !== table.id)
      if (wasCurrent) {
        if (tables.value.length > 0) {
          let targetId = null
          if (tableIndex >= 0) {
            const nextTable = tables.value[tableIndex]
            const prevTable = tables.value[tableIndex - 1]
            targetId = nextTable?.id || prevTable?.id
          }
          if (!targetId) {
            targetId = fallbackId || tables.value[0]?.id
          }
          if (targetId) {
            await selectTable(targetId, { force: true })
          }
        } else {
          currentTableId.value = null
          tableData.value = null
          currentViewId.value = null
        }
      }
    } catch (error) {
      console.error('删除表格失败:', error)
    }
  }

  // --- 字段管理 ---
  async function handleAddField(data) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可添加字段')) return
    try {
      await addTableField(currentTableId.value, data)
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('添加字段失败:', error)
    }
  }

  function applyQuickFieldSort(fieldKey, direction) {
    const targetFieldKey = typeof fieldKey === 'string' ? fieldKey.trim() : ''
    if (!targetFieldKey) return

    const nextSorts = [
      { field: targetFieldKey, direction },
      ...activeSorts.value.filter(sort => sort.field !== targetFieldKey),
    ]

    applySorts(nextSorts)
  }

  function clearQuickFieldSort(fieldKey) {
    const targetFieldKey = typeof fieldKey === 'string' ? fieldKey.trim() : ''
    if (!targetFieldKey) return
    applySorts(activeSorts.value.filter(sort => sort.field !== targetFieldKey))
  }

  function applyQuickFieldFilter(fieldKey, operator, value = '') {
    const targetFieldKey = typeof fieldKey === 'string' ? fieldKey.trim() : ''
    if (!targetFieldKey) return

    const nextFilters = activeFilters.value.filter(filter => filter.field !== targetFieldKey)
    const logic = nextFilters[0]?.logic === 'OR' ? 'OR' : 'AND'

    applyFilters({
      logic,
      filters: [
        ...nextFilters,
        {
          field: targetFieldKey,
          operator,
          value,
        },
      ],
    })
  }

  function clearQuickFieldFilter(fieldKey) {
    const targetFieldKey = typeof fieldKey === 'string' ? fieldKey.trim() : ''
    if (!targetFieldKey) return

    const nextFilters = activeFilters.value.filter(filter => filter.field !== targetFieldKey)
    applyFilters({
      logic: nextFilters[0]?.logic === 'OR' ? 'OR' : 'AND',
      filters: nextFilters,
    })
  }

  function getFieldSortDirection(fieldKey) {
    return activeSorts.value.find(sort => sort.field === fieldKey)?.direction || ''
  }

  function getFieldFilterOperator(fieldKey) {
    return activeFilters.value.find(filter => filter.field === fieldKey)?.operator || ''
  }

  function getFieldFilterLabel(fieldKey) {
    const operator = getFieldFilterOperator(fieldKey)
    switch (operator) {
      case 'is_not_empty':
        return '非空筛选'
      case 'is_empty':
        return '空值筛选'
      case 'contains':
        return '包含筛选'
      case 'equals':
        return '精准匹配'
      default:
        return operator ? '已筛选' : ''
    }
  }

  function isNumericFieldType(fieldType) {
    return ['number', 'currency', 'percent', 'progress', 'rating', 'auto_number'].includes(
      fieldType
    )
  }

  function isTemporalFieldType(fieldType) {
    return ['date', 'datetime', 'created_time', 'modified_time'].includes(fieldType)
  }

  function toggleQuickFieldSort(fieldKey, direction) {
    if (getFieldSortDirection(fieldKey) === direction) {
      clearQuickFieldSort(fieldKey)
      return
    }
    applyQuickFieldSort(fieldKey, direction)
  }

  function toggleQuickFieldPresenceFilter(fieldKey) {
    if (getFieldFilterOperator(fieldKey) === 'is_not_empty') {
      clearQuickFieldFilter(fieldKey)
      return
    }
    applyQuickFieldFilter(fieldKey, 'is_not_empty')
  }

  function clearQuickFieldState(fieldKey) {
    clearQuickFieldSort(fieldKey)
    clearQuickFieldFilter(fieldKey)
  }

  function openFieldContextMenu(e, field) {
    const isFieldFiltered = activeFilters.value.some(filter => filter.field === field.fieldKey)
    const isFieldSorted = activeSorts.value.some(sort => sort.field === field.fieldKey)

    contextMenu.x = e.clientX
    contextMenu.y = e.clientY
    contextMenu.items = [
      {
        label: '按此列升序',
        icon: 'icon-arrow-up',
        action: () => applyQuickFieldSort(field.fieldKey, 'asc'),
      },
      {
        label: '按此列降序',
        icon: 'icon-arrow-down',
        action: () => applyQuickFieldSort(field.fieldKey, 'desc'),
      },
      ...(isFieldSorted
        ? [
            {
              label: '清除该列排序',
              icon: 'icon-close',
              action: () => clearQuickFieldSort(field.fieldKey),
            },
          ]
        : []),
      {
        label: '筛选该列非空',
        icon: 'icon-filter',
        action: () => applyQuickFieldFilter(field.fieldKey, 'is_not_empty'),
      },
      {
        label: '筛选该列为空',
        icon: 'icon-filter',
        action: () => applyQuickFieldFilter(field.fieldKey, 'is_empty'),
      },
      ...(isFieldFiltered
        ? [
            {
              label: '清除该列筛选',
              icon: 'icon-close',
              action: () => clearQuickFieldFilter(field.fieldKey),
            },
          ]
        : []),
      {
        label: '打开完整筛选面板',
        icon: 'icon-filter',
        action: () => {
          showFilterPanel.value = true
        },
      },
      {
        label: '打开完整排序面板',
        icon: 'icon-sort',
        action: () => {
          showSortPanel.value = true
        },
      },
      ...(canManageCurrentTable.value
        ? [
            {
              label: '在字段面板中查看',
              icon: 'icon-settings',
              action: () => openFieldManagerFor(field),
            },
            { label: '重命名字段', icon: 'icon-edit', action: () => startRenameField(field) },
            { label: '编辑字段', icon: 'icon-edit', action: () => startEditField(field) },
            {
              label: '删除字段',
              icon: 'icon-delete',
              danger: true,
              action: () => handleDeleteField(field),
            },
          ]
        : []),
      { divider: true },
      {
        label: frozenFields.value.has(field.fieldKey) ? '取消冻结列' : '冻结此列',
        icon: 'icon-lock',
        action: () => toggleFreezeField(field.fieldKey),
      },
    ]
    contextMenu.show = true
  }

  async function openFieldManagerFor(field) {
    if (!field) return
    showFieldManager.value = true
    fieldPanelSearch.value = ''
    collapsedFieldSectionKeys.value = collapsedFieldSectionKeys.value.filter(
      key => key !== resolveFieldSectionKey(field)
    )
    focusedFieldId.value = field.id
    await nextTick()
    const target = document.querySelector(`[data-field-id="${field.id}"]`)
    target?.scrollIntoView?.({ behavior: 'smooth', block: 'nearest' })
  }

  function startEditField(field) {
    if (!ensureCanManageAction('仅创建人可编辑字段')) return
    focusedFieldId.value = field.id
    editFieldForm.id = field.id
    editFieldForm.name = field.name
    editFieldForm.fieldType = field.fieldType
    editFieldForm.width = field.width || 150
    editFieldForm.options = field.options?.options
      ? JSON.parse(JSON.stringify(field.options.options))
      : []
    showEditFieldDialog.value = true
  }

  async function saveEditField() {
    if (
      !editFieldForm.name ||
      !currentTableId.value ||
      !ensureCanManageAction('仅创建人可编辑字段')
    )
      return
    try {
      const data = {
        name: editFieldForm.name,
        fieldType: editFieldForm.fieldType,
        width: editFieldForm.width,
        options: null,
      }
      if (
        ['select', 'multi_select'].includes(editFieldForm.fieldType) &&
        editFieldForm.options.length > 0
      ) {
        data.options = { options: editFieldForm.options }
      }
      await updateTableField(currentTableId.value, editFieldForm.id, data)
      showEditFieldDialog.value = false
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('更新字段失败:', error)
    }
  }

  async function handleDeleteField(field) {
    if (!ensureCanManageAction('仅创建人可删除字段')) return
    if (!confirm(`确定删除字段「${field.name}」？相关数据将丢失。`)) return
    try {
      await deleteTableField(currentTableId.value, field.id)
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('删除字段失败:', error)
    }
  }

  // --- 视图管理 ---
  async function openCollectionFormView() {
    if (!currentTableId.value || !tableData.value?.views) return
    const existing = tableData.value.views.find(v => v.viewType === 'form')
    if (existing) {
      currentViewId.value = existing.id
      return
    }
    if (!ensureCanManageAction('仅创建人可新建表单视图')) return
    await handleCreateView('form')
  }

  async function handleCreateView(viewType) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可创建视图')) return
    const nameMap = {
      grid: '表格视图',
      kanban: '看板视图',
      grouped: '分组视图',
      gallery: '画廊视图',
      form: '表单视图',
      statistics: '统计视图',
    }
    const config = {}
    if (viewType === 'kanban') {
      const defaultGroupField = resolveGroupField(tableData.value?.fields, 'field_status', {
        requireOptions: true,
      })?.fieldKey
      if (defaultGroupField) config.groupBy = defaultGroupField
    }
    if (viewType === 'grouped') {
      const defaultGroupField = resolveGroupField(tableData.value?.fields, 'field_status')?.fieldKey
      if (defaultGroupField) config.groupBy = defaultGroupField
    }
    if (['kanban', 'gallery', 'grouped'].includes(viewType)) {
      config.previewLimit = 3
    }
    try {
      const res = await createTableView(currentTableId.value, {
        name: nameMap[viewType] || '新视图',
        viewType,
        config,
      })
      tableData.value.views.push(res)
      currentViewId.value = res.id
    } catch (error) {
      console.error('创建视图失败:', error)
    }
  }

  async function handleCreateViewAndClose(viewType) {
    try {
      await handleCreateView(viewType)
    } finally {
      showAddViewMenu.value = false
    }
  }

  function openViewContextMenu(e, view) {
    if (!ensureCanManageAction('仅创建人可管理视图')) return
    contextMenu.x = e.clientX
    contextMenu.y = e.clientY
    const items = [
      { label: '重命名', icon: 'icon-edit', action: () => startRenameView(view) },
      {
        label: '删除视图',
        icon: 'icon-delete',
        danger: true,
        action: () => handleDeleteView(view),
      },
    ]

    if (supportsCardPreview(view.viewType)) {
      items.splice(1, 0, {
        label: '视图配置',
        icon: 'icon-layout',
        action: () => openCardPreviewConfig(view),
      })
    }

    contextMenu.items = items
    contextMenu.show = true
  }

  function startRenameView(view) {
    if (!ensureCanManageAction('仅创建人可重命名视图')) return
    viewRenameRequest.value = {
      id: view.id,
      token: Date.now(),
    }
  }

  async function handleRenameView(viewId, newName) {
    if (!ensureCanManageAction('仅创建人可重命名视图')) {
      return
    }
    if (!currentTableId.value || !viewId || !newName?.trim()) {
      return
    }
    try {
      await updateTableView(currentTableId.value, viewId, {
        name: newName.trim(),
      })
      const targetView = tableData.value?.views?.find(view => String(view.id) === String(viewId))
      if (targetView) {
        targetView.name = newName.trim()
      }
    } catch (error) {
      console.error('重命名视图失败:', error)
    }
  }

  function startRenameField(field) {
    if (!ensureCanManageAction('仅创建人可重命名字段')) return
    renamingFieldId.value = field.id
    renameFieldName.value = field.name
  }

  async function finishRenameField() {
    if (!ensureCanManageAction('仅创建人可重命名字段')) {
      renamingFieldId.value = null
      return
    }
    if (!renamingFieldId.value || !renameFieldName.value.trim()) {
      renamingFieldId.value = null
      return
    }
    try {
      await updateTableField(currentTableId.value, renamingFieldId.value, {
        name: renameFieldName.value.trim(),
      })
      const f = tableData.value.fields.find(f => f.id === renamingFieldId.value)
      if (f) f.name = renameFieldName.value.trim()
    } catch (error) {
      console.error('重命名字段失败:', error)
    } finally {
      renamingFieldId.value = null
    }
  }

  async function handleDeleteView(view) {
    if (!ensureCanManageAction('仅创建人可删除视图')) return
    if (tableData.value.views.length <= 1) {
      alert('至少保留一个视图')
      return
    }
    if (!confirm(`确定删除视图「${view.name}」？`)) return
    try {
      await deleteTableView(currentTableId.value, view.id)
      tableData.value.views = tableData.value.views.filter(v => v.id !== view.id)
      if (currentViewId.value === view.id) {
        currentViewId.value = tableData.value.views[0]?.id
      }
    } catch (error) {
      console.error('删除视图失败:', error)
    }
  }

  // --- 记录管理 ---
  function openRecordDialog(record = null) {
    if (!record && !ensureCanManageAction('仅创建人可新增记录')) return
    editingRecord.value = record
    showRecordDialog.value = true
  }

  function openExpandedRecordEditor() {
    if (!expandedRecord.value) return
    openRecordDialog(expandedRecord.value)
    expandedRecord.value = null
  }

  async function handleSaveRecord(data) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可编辑记录')) return
    try {
      if (editingRecord.value) {
        await updateTableRecord(currentTableId.value, editingRecord.value.id, data)
      } else {
        await createTableRecord(currentTableId.value, data)
      }
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('保存记录失败:', error)
    }
  }

  async function addEmptyRecord() {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可新增记录')) return
    try {
      await createTableRecord(currentTableId.value, { field_title: '' })
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('添加记录失败:', error)
    }
  }

  async function addRecordWithStatus(statusId) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可新增记录')) return
    try {
      const groupField = resolvedKanbanGroupField.value?.fieldKey
      if (!groupField) return
      await createTableRecord(currentTableId.value, {
        field_title: '新记录',
        [groupField]: statusId,
      })
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('添加记录失败:', error)
    }
  }

  async function duplicateRecord(record) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可复制记录')) return
    try {
      const payload = normalizedFields.value.reduce((acc, field) => {
        const value = record?.[field.fieldKey]
        if (typeof value === 'undefined') return acc
        if (Array.isArray(value)) {
          acc[field.fieldKey] = [...value]
          return acc
        }
        if (value && typeof value === 'object') {
          acc[field.fieldKey] = JSON.parse(JSON.stringify(value))
          return acc
        }
        acc[field.fieldKey] = value
        return acc
      }, {})
      await createTableRecord(currentTableId.value, payload)
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('复制记录失败:', error)
    }
  }

  async function deleteRecord(recordId) {
    if (!ensureCanManageAction('仅创建人可删除记录')) return
    if (!confirm('确定删除此记录？')) return
    try {
      await deleteTableRecord(currentTableId.value, recordId)
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('删除记录失败:', error)
    }
  }

  function openRecordContextMenu(e, row) {
    if (!ensureCanManageAction('仅创建人可管理记录')) return
    contextMenu.x = e.clientX
    contextMenu.y = e.clientY
    contextMenu.items = [
      {
        label: '编辑记录',
        icon: 'icon-edit',
        action: () => {
          const record = tableData.value.records.find(r => r.id === row._id)
          if (record) openRecordDialog(record)
        },
      },
      { label: '填色', icon: 'icon-color', action: () => openColorPicker(e, row) },
      { label: '删除记录', icon: 'icon-delete', danger: true, action: () => deleteRecord(row._id) },
    ]
    contextMenu.show = true
  }

  // 颜色选择器
  function openColorPicker(e, row) {
    if (!ensureCanManageAction('仅创建人可修改记录颜色')) return
    colorPickerRecord.value = row
    colorPickerPos.x = e.clientX
    colorPickerPos.y = e.clientY
    showColorPicker.value = true
  }

  async function applyRecordColor(colorValue) {
    if (!colorPickerRecord.value || !ensureCanManageAction('仅创建人可修改记录颜色')) return
    try {
      await updateTableRecord(currentTableId.value, colorPickerRecord.value._id, {
        color: colorValue,
      })
      const record = tableData.value.records.find(r => r.id === colorPickerRecord.value._id)
      if (record) {
        if (!record.data) record.data = {}
        record.data.color = colorValue
      }
      showColorPicker.value = false
      colorPickerRecord.value = null
    } catch (error) {
      console.error('更新记录颜色失败:', error)
    }
  }

  // 单元格编辑
  function startCellEdit(row, fieldKey) {
    if (!canManageCurrentTable.value) return
    editingCell.value = { row: row?._id, col: fieldKey }
  }

  async function saveCellEdit(row, fieldKey, value) {
    editingCell.value = null
    if (!ensureCanManageAction('仅创建人可编辑单元格')) return
    const currentValue = row?.data?.[fieldKey] ?? row?.[fieldKey] ?? null
    if (currentValue === value) return
    try {
      await updateTableRecord(currentTableId.value, row._id, { [fieldKey]: value })
      // 本地更新
      const record = tableData.value.records.find(r => r.id === row._id)
      if (record) {
        if (!record.data) record.data = {}
        record.data[fieldKey] = value
      }
      if (row?.data) {
        row.data[fieldKey] = value
      }
      row[fieldKey] = value
    } catch (error) {
      console.error('更新记录失败:', error)
    }
  }

  // 选择
  function toggleSelectAll() {
    if (selectAll.value) {
      selectedRecords.value = filteredGridData.value.map(r => r._id)
    } else {
      selectedRecords.value = []
    }
  }

  function toggleSelect(id) {
    const idx = selectedRecords.value.indexOf(id)
    if (idx >= 0) {
      selectedRecords.value.splice(idx, 1)
    } else {
      selectedRecords.value.push(id)
    }
  }

  function clearSelectedRecords() {
    selectedRecords.value = []
    selectAll.value = false
  }

  watch(
    () => showFieldManager.value,
    visible => {
      if (!visible) {
        focusedFieldId.value = null
        fieldPanelSearch.value = ''
      }
    }
  )

  async function batchDelete() {
    if (selectedRecords.value.length === 0 || !ensureCanManageAction('仅创建人可批量删除记录'))
      return
    if (!confirm(`确定删除选中的 ${selectedRecords.value.length} 条记录？`)) return
    try {
      await deleteTableRecords(currentTableId.value, selectedRecords.value)
      selectedRecords.value = []
      selectAll.value = false
      selectTable(currentTableId.value, { force: true })
    } catch (error) {
      console.error('批量删除失败:', error)
    }
  }

  // 看板拖拽
  function onKanbanDragStart(e, record) {
    if (!canManageCurrentTable.value) {
      e.preventDefault()
      return
    }
    dragRecord.value = record
    e.dataTransfer.effectAllowed = 'move'
  }

  async function onKanbanDrop(e, statusId) {
    if (!dragRecord.value || !ensureCanManageAction('仅创建人可拖拽更新记录')) return
    const groupField = resolvedKanbanGroupField.value?.fieldKey
    if (!groupField) return
    const currentStatusId = resolveKanbanOptionId(dragRecord.value.data?.[groupField])
    if (String(currentStatusId ?? '') === String(statusId ?? '')) return
    try {
      await updateTableRecord(currentTableId.value, dragRecord.value.id, { [groupField]: statusId })
      if (dragRecord.value.data) {
        dragRecord.value.data[groupField] = statusId
      }
    } catch (error) {
      console.error('移动记录失败:', error)
    } finally {
      dragRecord.value = null
    }
  }

  // 表单视图提交
  // 表单录入视图由 FormCollectionView 组件处理

  // 看板辅助
  function getKanbanRecords(statusId) {
    return kanbanRecordsByOption.value[statusId] || []
  }

  function getKanbanPreviewRecords(statusId) {
    return kanbanPreviewRecordsByOption.value[statusId] || []
  }

  watch(
    () => [currentTableId.value, currentViewId.value],
    ([tableId, viewId]) => {
      const storageKey = getTableViewStorageKey(tableId)
      if (storageKey && viewId) {
        localStorage.setItem(storageKey, String(viewId))
      }
    }
  )

  watch(
    () => ({
      viewId: currentViewId.value,
      viewType: currentView.value?.viewType,
      groupBy: currentView.value?.config?.groupBy,
      fieldCount: normalizedFields.value.length,
    }),
    ({ viewType }) => {
      if (!supportsViewGrouping(viewType)) return

      const nextGroupedField = resolveConfigurableGroupField(currentView.value) || null
      if (groupedViewField.value !== nextGroupedField) {
        groupedViewField.value = nextGroupedField
      }
    },
    { immediate: true }
  )

  // 行展开
  function expandRecord(row) {
    const record = tableData.value?.records?.find(r => r.id === row._id)
    if (record) expandedRecord.value = record
  }

  // 单元格焦点
  function focusCell(row, col) {
    focusedCell.value = { row, col }
  }

  // 列拖拽调宽
  function startColResize(e, field) {
    resizingField.value = field
    resizeStartX.value = e.clientX
    resizeStartWidth.value = field.width || 150
    document.addEventListener('mousemove', onColResize)
    document.addEventListener('mouseup', stopColResize)
    document.body.style.cursor = 'col-resize'
    document.body.style.userSelect = 'none'
  }

  function onColResize(e) {
    if (!resizingField.value) return
    const diff = e.clientX - resizeStartX.value
    const newWidth = Math.max(
      GRID_COLUMN_MIN_WIDTH,
      Math.min(GRID_COLUMN_MAX_WIDTH, resizeStartWidth.value + diff)
    )
    resizingField.value.width = newWidth
  }

  function stopColResize() {
    if (resizingField.value && currentTableId.value && canManageCurrentTable.value) {
      updateTableField(currentTableId.value, resizingField.value.id, {
        width: resizingField.value.width,
      }).catch(() => {})
    }
    resizingField.value = null
    document.removeEventListener('mousemove', onColResize)
    document.removeEventListener('mouseup', stopColResize)
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }

  // Canvas Grid 事件处理
  function handleCanvasCellClick({ rowIndex, colIndex }) {
    const row = getGridCanvasRow(rowIndex)
    if (isGridGroupHeaderRow(row)) {
      toggleGroupCollapse(row.__groupKey)
      return
    }

    focusCell(rowIndex, colIndex)
    const field = visibleGridFields.value[colIndex]
    if (!row || !field || isGridSequenceField(field)) return
    if (isGridCheckboxLikeField(field)) {
      if (!canManageCurrentTable.value) return
      const oldVal = !!row.data?.[field.fieldKey]
      const newVal = !oldVal
      pushUndo({
        type: 'cellEdit',
        recordId: row._id,
        fieldKey: field.fieldKey,
        oldValue: oldVal,
        newValue: newVal,
      })
      saveCellEdit(row, field.fieldKey, newVal)
    }
  }

  function handleCanvasCellDblClick({ rowIndex, colIndex }) {
    const row = getGridCanvasRow(rowIndex)
    if (isGridGroupHeaderRow(row)) return
    const field = visibleGridFields.value[colIndex]
    if (isGridCheckboxLikeField(field)) {
      return
    }
    if (row && field && !isGridSequenceField(field)) {
      startCellEdit(row, field.fieldKey)
    }
  }

  function handleCanvasHeaderClick({ colIndex }) {
    const field = visibleGridFields.value[colIndex]
    if (!field || isGridSequenceField(field)) return

    const currentDirection = getFieldSortDirection(field.fieldKey)
    if (currentDirection === 'asc') {
      applyQuickFieldSort(field.fieldKey, 'desc')
      return
    }
    if (currentDirection === 'desc') {
      clearQuickFieldSort(field.fieldKey)
      return
    }
    applyQuickFieldSort(field.fieldKey, 'asc')
  }

  async function handleCanvasHeaderDblClick({ colIndex }) {
    const field = visibleGridFields.value[colIndex]
    if (!field || isGridSequenceField(field)) return
    if (!ensureCanManageAction('仅创建人可重命名字段')) return
    if (!currentTableId.value) return

    const currentName = String(field.name || '').trim()
    const inputName = window.prompt('请输入字段名称', currentName)
    if (inputName == null) return
    const nextName = inputName.trim()
    if (!nextName || nextName === currentName) return

    try {
      await updateTableField(currentTableId.value, field.id, { name: nextName })

      field.name = nextName
      const sourceField = tableData.value?.fields?.find(
        item =>
          String(item.id) === String(field.id) ||
          String(item.fieldKey || '') === String(field.fieldKey || '')
      )
      if (sourceField) {
        sourceField.name = nextName
      }
    } catch (error) {
      console.error('重命名字段失败:', error)
    }
  }

  function handleCanvasRowSelect({ rowIndex }) {
    const row = getGridCanvasRow(rowIndex)
    if (isGridGroupHeaderRow(row)) {
      toggleGroupCollapse(row.__groupKey)
      return
    }
    if (row) {
      toggleSelect(row._id)
    }
  }

  function handleCanvasColumnResize({ colIndex, width }) {
    const field = visibleGridFields.value[colIndex]
    if (field) {
      field.width = width
      if (isGridSequenceField(field)) return
      if (currentTableId.value && canManageCurrentTable.value) {
        updateTableField(currentTableId.value, field.id, { width }).catch(() => {})
      }
    }
  }

  function handleCanvasCellEdit({ rowIndex, colIndex, value }) {
    const row = getGridCanvasRow(rowIndex)
    if (isGridGroupHeaderRow(row)) return
    const field = visibleGridFields.value[colIndex]
    if (row && field && !isGridSequenceField(field)) {
      saveCellEdit(row, field.fieldKey, value)
    }
  }

  // 键盘导航（Grid 视图）
  function handleGridKeydown(e) {
    // Ctrl+Z / Ctrl+Shift+Z for undo/redo
    if ((e.ctrlKey || e.metaKey) && e.key === 'z') {
      e.preventDefault()
      if (e.shiftKey) handleRedo()
      else handleUndo()
      return
    }
    // Ctrl+C for copy
    if ((e.ctrlKey || e.metaKey) && e.key === 'c' && focusedCell.value && !editingCell.value) {
      e.preventDefault()
      const rowData = getGridCanvasRow(focusedCell.value.row)
      if (isGridGroupHeaderRow(rowData)) return
      const field = visibleGridFields.value[focusedCell.value.col]
      if (rowData && field) {
        const val = rowData.data?.[field.fieldKey]
        if (val != null) navigator.clipboard?.writeText(String(val))
      }
      return
    }
    // Ctrl+V for paste
    if ((e.ctrlKey || e.metaKey) && e.key === 'v' && focusedCell.value && !editingCell.value) {
      e.preventDefault()
      navigator.clipboard?.readText().then(text => {
        if (!text) return
        const rowData = getGridCanvasRow(focusedCell.value.row)
        if (isGridGroupHeaderRow(rowData)) return
        const field = visibleGridFields.value[focusedCell.value.col]
        if (
          rowData &&
          field &&
          !['formula', 'created_time', 'modified_time', 'auto_number'].includes(field.fieldType)
        ) {
          const oldVal = rowData.data?.[field.fieldKey]
          pushUndo({
            type: 'cellEdit',
            recordId: rowData._id,
            fieldKey: field.fieldKey,
            oldValue: oldVal,
            newValue: text,
          })
          saveCellEdit(rowData, field.fieldKey, text)
        }
      })
      return
    }

    if (!focusedCell.value || editingCell.value) return
    const { row, col } = focusedCell.value
    const maxRow = gridCanvasRows.value.length - 1
    const maxCol = visibleGridFields.value.length - 1

    switch (e.key) {
      case 'ArrowDown':
        e.preventDefault()
        if (maxRow < 0) break
        {
          const nextRow = findNextGridDataRow(Math.min(row + 1, maxRow), 1)
          if (nextRow >= 0) focusedCell.value = { row: nextRow, col }
        }
        break
      case 'ArrowUp':
        e.preventDefault()
        if (maxRow < 0) break
        {
          const nextRow = findNextGridDataRow(Math.max(row - 1, 0), -1)
          if (nextRow >= 0) focusedCell.value = { row: nextRow, col }
        }
        break
      case 'ArrowRight':
      case 'Tab':
        if (!e.shiftKey) {
          e.preventDefault()
          if (col < maxCol) {
            focusedCell.value = { row, col: col + 1 }
          } else if (row < maxRow) {
            const nextRow = findNextGridDataRow(row + 1, 1)
            if (nextRow >= 0) focusedCell.value = { row: nextRow, col: 0 }
          }
        } else {
          e.preventDefault()
          if (col > 0) {
            focusedCell.value = { row, col: col - 1 }
          } else if (row > 0) {
            const prevRow = findNextGridDataRow(row - 1, -1)
            if (prevRow >= 0) focusedCell.value = { row: prevRow, col: maxCol }
          }
        }
        break
      case 'ArrowLeft':
        e.preventDefault()
        if (col > 0) {
          focusedCell.value = { row, col: col - 1 }
        } else if (row > 0) {
          const prevRow = findNextGridDataRow(row - 1, -1)
          if (prevRow >= 0) focusedCell.value = { row: prevRow, col: maxCol }
        }
        break
      case 'Enter': {
        e.preventDefault()
        const rowData = getGridCanvasRow(row)
        if (isGridGroupHeaderRow(rowData)) {
          toggleGroupCollapse(rowData.__groupKey)
          break
        }
        const field = visibleGridFields.value[col]
        if (rowData && field && isGridCheckboxLikeField(field)) {
          const oldVal = !!rowData.data?.[field.fieldKey]
          pushUndo({
            type: 'cellEdit',
            recordId: rowData._id,
            fieldKey: field.fieldKey,
            oldValue: oldVal,
            newValue: !oldVal,
          })
          saveCellEdit(rowData, field.fieldKey, !oldVal)
        } else if (rowData && field && !isGridSequenceField(field)) {
          startCellEdit(rowData, field.fieldKey)
        }
        break
      }
      case 'Escape':
        e.preventDefault()
        focusedCell.value = null
        break
      case 'Delete':
      case 'Backspace': {
        e.preventDefault()
        const rd = getGridCanvasRow(row)
        if (isGridGroupHeaderRow(rd)) break
        const fd = visibleGridFields.value[col]
        if (
          rd &&
          fd &&
          !['formula', 'created_time', 'modified_time', 'auto_number'].includes(fd.fieldType)
        ) {
          const oldVal = rd.data?.[fd.fieldKey]
          pushUndo({
            type: 'cellEdit',
            recordId: rd._id,
            fieldKey: fd.fieldKey,
            oldValue: oldVal,
            newValue: null,
          })
          saveCellEdit(rd, fd.fieldKey, null)
        }
        break
      }
      case ' ': {
        const rd2 = getGridCanvasRow(row)
        if (isGridGroupHeaderRow(rd2)) {
          e.preventDefault()
          toggleGroupCollapse(rd2.__groupKey)
          break
        }
        const fd2 = visibleGridFields.value[col]
        if (rd2 && isGridCheckboxLikeField(fd2)) {
          e.preventDefault()
          const oldVal = !!rd2.data?.[fd2.fieldKey]
          pushUndo({
            type: 'cellEdit',
            recordId: rd2._id,
            fieldKey: fd2.fieldKey,
            oldValue: oldVal,
            newValue: !oldVal,
          })
          saveCellEdit(rd2, fd2.fieldKey, !oldVal)
        }
        break
      }
    }
  }

  // ==================== AI 功能 ====================

  const hasAiFields = computed(
    () => tableData.value?.fields?.some(f => f.fieldType === 'ai_autofill') ?? false
  )

  async function handleBatchAiAutofill() {
    if (
      !currentTableId.value ||
      aiAutofilling.value ||
      !ensureCanManageAction('仅创建人可执行 AI 填充')
    )
      return
    const aiFields = tableData.value?.fields?.filter(f => f.fieldType === 'ai_autofill') || []
    if (!aiFields.length) return

    aiAutofilling.value = true
    try {
      for (const field of aiFields) {
        const opts = field.options || {}
        await aiAutofillField(currentTableId.value, {
          fieldId: field.id,
          prompt: opts.prompt || '',
          sourceFields: opts.sourceFields || [],
          aiMode: opts.aiMode || 'autofill',
        })
      }
      await selectTable(currentTableId.value, { force: true })
    } catch (e) {
      console.error('AI autofill error:', e)
    } finally {
      aiAutofilling.value = false
    }
  }

  // 全局点击关闭菜单
  function handleGlobalClick(e) {
    // 不要在点击添加视图按钮时关闭菜单
    if (e.target.closest('button[title="添加视图"]')) {
      return
    }

    if (!e.target.closest('.fixed.z-\\[100\\]')) {
      contextMenu.show = false
      showAddViewMenu.value = false
      showColorPicker.value = false
    }
  }

  // 切换添加视图菜单
  function handleAddViewClick(e) {
    if (!ensureCanManageAction('仅创建人可添加视图')) return
    e?.stopPropagation?.()

    if (showAddViewMenu.value) {
      showAddViewMenu.value = false
      return
    }

    const button =
      e?.currentTarget ||
      e?.target?.closest?.('button') ||
      document.querySelector('button[title="添加视图"]')
    if (!button) {
      showAddViewMenu.value = true
      return
    }
    const rect = button.getBoundingClientRect()
    const menuWidth = 176 // 44 * 4 = 176px (w-44)
    const menuHeight = 200 // 估算菜单高度

    // 计算菜单位置，避免溢出屏幕
    let x = rect.left
    let y = rect.bottom + 4

    // 如果菜单会溢出右侧，则向左对齐
    if (x + menuWidth > window.innerWidth) {
      x = rect.right - menuWidth
    }

    // 如果菜单会溢出底部，则向上显示
    if (y + menuHeight > window.innerHeight) {
      y = rect.top - menuHeight - 4
    }

    addViewMenuPos.x = Math.max(8, x) // 至少距离左边缘 8px
    addViewMenuPos.y = Math.max(8, y) // 至少距离顶部 8px
    showAddViewMenu.value = true
  }

  // 快捷键
  function handleKeydown(e) {
    const target = e.target
    const isEditableTarget =
      target instanceof window.HTMLElement &&
      (target.isContentEditable ||
        !!target.closest('input, textarea, select, [contenteditable="true"]'))

    // 输入态下不触发全局快捷键和 Esc 关闭，避免打断编辑/焦点
    if (isEditableTarget || e.isComposing) {
      return
    }

    if ((e.ctrlKey || e.metaKey) && e.key === 'k') {
      e.preventDefault()
      document.getElementById('smart-table-search-input')?.focus()
    }
    if ((e.ctrlKey || e.metaKey) && e.key === 'n') {
      e.preventDefault()
      openRecordDialog()
    }
    if (e.key === 'Escape') {
      closeTransientOverlays()
      editingCell.value = null
    }
  }

  const onAiRefresh = target => {
    if (typeof target !== 'string') return
    if (target.startsWith('smart_table:')) loadTables()
  }

  onMounted(() => {
    syncMobileWorkbenchState()
    loadTables()
    document.addEventListener('keydown', handleKeydown)
    document.addEventListener('click', handleGlobalClick)
    window.addEventListener('resize', syncMobileWorkbenchState)
    window.emitter?.on('ai-data-refresh', onAiRefresh)
  })

  onUnmounted(() => {
    setBodyScrollLock(false)
    document.removeEventListener('keydown', handleKeydown)
    document.removeEventListener('click', handleGlobalClick)
    window.removeEventListener('resize', syncMobileWorkbenchState)
    window.emitter?.off('ai-data-refresh', onAiRefresh)
  })
</script>

<style scoped>
  /* ==================== 飞书多维表格布局 ==================== */
  .smart-table-container {
    height: calc(100vh - 64px);
    height: calc(100svh - 64px);
    height: calc(100dvh - 64px);
    background-color: var(--st-bg-surface);
    font-family: var(--st-font-family);
  }

  /* 飞书主工作区：ViewTabs + Toolbar + 内容区 垂直堆叠 */
  .st-feishu-workspace {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-height: 0;
    overflow: hidden;
    background: var(--st-bg-elevated);
  }

  /* 飞书顶部区域：ViewTabs 行 + Toolbar 行 */
  .st-feishu-header {
    display: flex;
    flex-direction: column;
    flex-shrink: 0;
    border-bottom: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
  }

  /* 飞书内容区 */
  .st-feishu-body {
    display: flex;
    flex: 1;
    min-height: 0;
    overflow: hidden;
  }

  .st-mobile-workbench-entry {
    display: none;
  }

  .st-entry-tip {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin: 8px 12px 0;
    padding: 10px 12px;
    border: 1px solid var(--st-info-light);
    border-radius: 12px;
    background: var(--st-info-light);
  }

  .st-entry-tip--empty {
    margin-bottom: 8px;
  }

  .st-entry-tip-copy {
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-entry-tip-kicker {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--color-brandColor, #3370ff);
  }

  .st-entry-tip-title {
    color: var(--st-text-primary);
    font-size: 13px;
    line-height: 1.4;
  }

  .st-entry-tip-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.65;
  }

  .st-entry-tip-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-entry-tip-pill {
    display: inline-flex;
    align-items: center;
    padding: 4px 10px;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
  }

  .st-entry-tip-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    justify-content: flex-end;
    flex-shrink: 0;
  }

  .st-entry-tip-btn {
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    border-radius: 10px;
    padding: 6px 10px;
    font-size: 12px;
    font-weight: 600;
    transition: all 0.18s ease;
  }

  .st-entry-tip-btn:hover {
    border-color: var(--st-info-light);
    color: var(--st-text-primary);
  }

  .st-entry-tip-btn--primary {
    background: var(--color-brandColor, #3370ff);
    border-color: var(--color-brandColor, #3370ff);
    color: var(--st-text-on-brand);
    box-shadow: none;
  }

  .st-entry-tip-btn--ghost {
    background: transparent;
    color: var(--st-text-secondary);
  }

  .st-mobile-sidebar-backdrop {
    position: fixed;
    inset: 0;
    min-height: 100vh;
    min-height: 100svh;
    min-height: 100dvh;
    z-index: 220;
    display: flex;
    align-items: stretch;
    justify-content: flex-start;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(8px);
  }

  .st-mobile-sidebar-shell {
    width: min(88vw, 360px);
    max-width: 100%;
    height: 100%;
    min-height: 100vh;
    min-height: 100svh;
    min-height: 100dvh;
    display: flex;
    flex-direction: column;
    border-right: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    box-shadow: var(--st-shadow-lg);
  }

  .st-mobile-sidebar-shell :deep(.st-sidebar) {
    height: 100%;
  }

  .st-mobile-sidebar-shell :deep(.st-sidebar--mobile) {
    padding: 12px 10px calc(14px + env(safe-area-inset-bottom));
  }

  .st-mobile-sidebar-shell :deep(.st-sidebar-scroll) {
    padding-left: 0;
    padding-right: 0;
  }

  .st-mobile-sidebar-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    padding: 18px 16px 14px;
    border-bottom: 1px solid var(--st-border);
  }

  .st-mobile-sidebar-kicker {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    padding: 0 9px;
    border-radius: 999px;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    color: var(--st-brand);
    background: var(--st-brand-light);
  }

  .st-mobile-sidebar-title {
    margin-top: 8px;
    font-size: 17px;
    font-weight: 700;
    color: var(--st-text-primary);
    line-height: 1.3;
  }

  .st-mobile-sidebar-close {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 32px;
    border-radius: 999px;
    color: var(--st-text-muted);
  }

  .st-mobile-sidebar-body {
    display: flex;
    flex-direction: column;
    gap: 10px;
    flex: 1;
    overflow-y: auto;
    padding: 14px 12px calc(16px + env(safe-area-inset-bottom));
  }

  .st-mobile-sidebar-create {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 40px;
    border-radius: 12px;
    border: 1px solid var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 13px;
    font-weight: 600;
  }

  .st-mobile-sidebar-empty {
    border-radius: 12px;
    border: 1px dashed rgba(203, 213, 225, 0.85);
    padding: 16px 14px;
    color: var(--st-text-muted);
    font-size: 13px;
  }

  .st-mobile-sidebar-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .st-mobile-sidebar-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    min-height: 42px;
    border-radius: 12px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    padding: 0 12px;
    text-align: left;
  }

  .st-mobile-sidebar-item--active {
    border-color: var(--st-indigo-border);
    background: var(--st-brand-light);
  }

  .st-mobile-sidebar-item-name {
    min-width: 0;
    flex: 1;
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-secondary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .st-mobile-sidebar-item-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 24px;
    height: 22px;
    border-radius: 999px;
    padding: 0 7px;
    background: var(--st-bg-active);
    color: var(--st-text-muted);
    font-size: 11px;
    font-weight: 600;
  }

  /* ==================== Sidebar (Feishu Style) ==================== */
  .st-sidebar-shell {
    width: var(--st-sidebar-width);
    flex-shrink: 0;
    min-width: 0;
    overflow: hidden;
    transition: width 0.24s ease;
  }

  .st-sidebar-shell--collapsed {
    width: 0;
  }

  .st-sidebar-shell--collapsed :deep(.st-sidebar) {
    pointer-events: none;
  }

  .st-sidebar-reopen-btn {
    position: absolute;
    top: 14px;
    left: 12px;
    z-index: 85;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    border: 1px solid var(--st-border-strong);
    border-radius: 9px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    box-shadow: var(--st-shadow-sm);
    transition:
      background-color 0.18s ease,
      border-color 0.18s ease,
      color 0.18s ease;
  }

  .st-sidebar-reopen-btn:hover {
    background: var(--st-bg-hover);
    border-color: var(--st-border-strong);
    color: var(--st-text-primary);
  }

  :deep(.st-sidebar) {
    width: var(--st-sidebar-width);
    flex-shrink: 0;
  }
  :deep(.st-sidebar-frame) {
    background: var(--st-bg-body);
    border-right: 1px solid var(--st-border-light);
  }
  :deep(.st-sidebar-scroll::-webkit-scrollbar) {
    width: 4px;
  }
  :deep(.st-sidebar-scroll::-webkit-scrollbar-thumb) {
    background: var(--st-border-strong);
    border-radius: var(--st-radius-full);
  }

  .st-surface {
    background: var(--st-bg-elevated);
  }

  .st-workspace-shell {
    display: flex;
    flex: 1;
    min-height: 0;
    flex-direction: column;
    gap: 12px;
    padding: 10px 12px 12px;
  }

  .st-workspace-overview {
    display: grid;
    grid-template-columns: minmax(0, 1.4fr) minmax(320px, 1fr);
    gap: 12px;
    padding: 14px 16px;
    border: 1px solid var(--st-info-light);
    border-radius: 20px;
    background:
      radial-gradient(circle at top left, var(--st-info-light), transparent 28%),
      linear-gradient(180deg, var(--st-bg-elevated), var(--st-bg-body));
    box-shadow: var(--st-shadow-md);
  }

  .st-workspace-overview-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 10px;
  }

  .st-workspace-overview--compact {
    grid-template-columns: minmax(0, 1.8fr) minmax(320px, 0.9fr);
    align-items: end;
  }

  .st-workspace-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-workspace-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-workspace-title {
    margin: 0;
    font-size: clamp(26px, 2.5vw, 34px);
    line-height: 1.02;
    font-weight: 800;
    letter-spacing: -0.05em;
    color: var(--st-text-primary);
  }

  .st-workspace-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
  }

  .st-workspace-badge--grid {
    background: var(--st-success-light);
    color: var(--st-teal);
  }

  .st-workspace-badge--kanban {
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .st-workspace-badge--form {
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent);
  }

  .st-workspace-badge--grouped,
  .st-workspace-badge--statistics,
  .st-workspace-badge--calendar,
  .st-workspace-badge--gallery,
  .st-workspace-badge--neutral {
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-workspace-badge--edit {
    background: var(--st-success-light);
    color: var(--st-success);
  }

  .st-workspace-badge--viewer {
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .st-workspace-desc {
    margin: 0;
    max-width: 680px;
    font-size: 13px;
    line-height: 1.6;
    color: var(--st-text-secondary);
  }

  .st-workspace-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-workspace-tag {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-workspace-metrics {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .st-workspace-mini-stats {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .st-workspace-mini-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 4px;
    padding: 12px 14px;
    border-radius: 16px;
    border: 1px solid var(--st-border);
    border-radius: 16px;
    background: var(--st-bg-elevated);
  }

  .st-workspace-mini-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-workspace-mini-value {
    font-size: 16px;
    font-weight: 800;
    letter-spacing: -0.03em;
    color: var(--st-text-primary);
  }

  .st-workspace-metric-card {
    display: flex;
    min-height: 112px;
    flex-direction: column;
    justify-content: space-between;
    gap: 8px;
    padding: 14px;
    border-radius: 22px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-sm);
  }

  .st-workspace-metric-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-workspace-metric-value {
    font-size: 22px;
    font-weight: 800;
    letter-spacing: -0.04em;
    color: var(--st-text-primary);
  }

  .st-workspace-metric-hint {
    font-size: 12px;
    line-height: 1.5;
    color: var(--st-text-muted);
  }

  .st-workspace-stack {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .st-workspace-stack--compact {
    gap: 10px;
  }

  .st-view-command-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 10px 14px;
    border: 1px solid var(--st-border);
    border-radius: 16px;
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-sm);
  }

  .st-view-command-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 6px;
  }

  .st-view-command-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .st-view-command-title {
    font-size: 14px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-view-command-badge {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 700;
  }

  .st-view-command-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.5;
    color: var(--st-text-muted);
  }

  .st-view-command-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }

  .st-view-command-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 10px;
    font-weight: 700;
  }

  .st-view-command-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 8px;
  }

  .st-view-command-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 10px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
    transition:
      border-color 0.2s ease,
      background 0.2s ease,
      color 0.2s ease;
  }

  .st-view-command-btn:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
  }

  .st-view-command-btn--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-workspace-recipe-strip {
    display: grid;
    grid-template-columns: minmax(0, 1.05fr) minmax(380px, 1.45fr);
    gap: 12px;
    padding: 14px 16px;
    border: 1px solid var(--st-info-light);
    border-radius: 24px;
    background:
      radial-gradient(circle at top right, var(--st-info-light), transparent 38%),
      linear-gradient(180deg, var(--st-bg-elevated), var(--st-bg-body));
    box-shadow: var(--st-shadow-md);
  }

  .st-workspace-recipe-copy,
  .st-workspace-recipe-main {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  .st-workspace-recipe-copy {
    gap: 10px;
  }

  .st-workspace-recipe-main {
    gap: 12px;
  }

  .st-workspace-recipe-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-workspace-recipe-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-workspace-recipe-title {
    margin: 0;
    font-size: 20px;
    font-weight: 800;
    letter-spacing: -0.04em;
    color: var(--st-text-primary);
  }

  .st-workspace-recipe-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-workspace-recipe-desc {
    margin: 0;
    max-width: 680px;
    font-size: 13px;
    line-height: 1.7;
    color: var(--st-text-secondary);
  }

  .st-workspace-recipe-pills,
  .st-workspace-recipe-actions,
  .st-grid-empty-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-workspace-recipe-pill,
  .st-grid-empty-pill {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-workspace-recipe-pill--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-workspace-recipe-pill--density,
  .st-workspace-recipe-pill--sort {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-workspace-recipe-pill--success {
    border-color: var(--st-success-light);
    background: var(--st-success-light);
    color: var(--st-success);
  }

  .st-workspace-recipe-pill--muted {
    border-color: var(--st-warning-light);
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .st-workspace-recipe-pill--search,
  .st-workspace-recipe-pill--group {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-workspace-recipe-pill--filter {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-workspace-recipe-cards {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .st-workspace-recipe-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 8px;
    padding: 16px;
    border-radius: 20px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-sm);
  }

  .st-workspace-recipe-card-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-workspace-recipe-card-value {
    font-size: 18px;
    font-weight: 800;
    line-height: 1.3;
    color: var(--st-text-primary);
  }

  .st-workspace-recipe-card-hint {
    font-size: 12px;
    line-height: 1.6;
    color: var(--st-text-muted);
  }

  .st-workspace-recipe-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 38px;
    padding: 0 14px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
    transition:
      border-color 0.2s ease,
      background 0.2s ease,
      color 0.2s ease,
      transform 0.2s ease,
      box-shadow 0.2s ease;
  }

  .st-workspace-recipe-btn:hover {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    transform: translateY(-1px);
  }

  .st-workspace-recipe-btn--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .st-view-rail {
    display: grid;
    grid-template-columns: minmax(0, 1.2fr) minmax(360px, 1.6fr);
    gap: 12px;
    padding: 14px 16px;
    border: 1px solid var(--st-info-light);
    border-radius: 26px;
    background:
      radial-gradient(circle at top left, var(--st-info-light), transparent 34%),
      linear-gradient(180deg, var(--st-bg-elevated), var(--st-bg-body));
    box-shadow: var(--st-shadow-md);
  }

  .st-view-rail-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 10px;
  }

  .st-view-rail-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-indigo-light);
    color: var(--st-indigo);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-view-rail-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-view-rail-title {
    margin: 0;
    font-size: 20px;
    font-weight: 800;
    letter-spacing: -0.04em;
    color: var(--st-text-primary);
  }

  .st-view-rail-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-view-rail-badge--edit {
    background: var(--st-success-light);
    color: var(--st-success);
  }

  .st-view-rail-badge--viewer {
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .st-view-rail-desc {
    margin: 0;
    max-width: 680px;
    font-size: 13px;
    line-height: 1.7;
    color: var(--st-text-secondary);
  }

  .st-view-rail-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-view-rail-pill {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-view-rail-pill--density {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-view-rail-pill--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-view-rail-pill--filter {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-view-rail-pill--sort {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-view-rail-pill--group {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-view-rail-pill--field {
    border-color: var(--st-ai-accent-border);
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent);
  }

  .st-view-rail-main {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 12px;
  }

  .st-view-rail-highlights {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .st-view-rail-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 6px;
    padding: 14px 16px;
    border-radius: 18px;
    border: 1px solid rgba(226, 232, 240, 0.86);
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.1), transparent 36%);
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.78);
  }

  .st-view-rail-card-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-view-rail-card-value {
    font-size: 18px;
    font-weight: 800;
    line-height: 1.1;
    color: var(--st-text-primary);
    letter-spacing: -0.04em;
  }

  .st-view-rail-card-hint {
    font-size: 12px;
    line-height: 1.5;
    color: var(--st-text-muted);
  }

  .st-view-rail-controls {
    display: grid;
    grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr);
    gap: 10px;
  }

  .st-view-density-switch {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
  }

  .st-view-density-btn {
    display: flex;
    min-height: 72px;
    flex-direction: column;
    align-items: flex-start;
    justify-content: center;
    gap: 4px;
    padding: 12px 14px;
    border-radius: 16px;
    border: 1px solid rgba(203, 213, 225, 0.84);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    text-align: left;
    transition:
      transform 0.2s ease,
      border-color 0.2s ease,
      background-color 0.2s ease,
      box-shadow 0.2s ease;
  }

  .st-view-density-btn:hover {
    border-color: var(--st-border-brand);
    background: var(--st-bg-sunken);
    transform: translateY(-1px);
    box-shadow: 0 10px 18px rgba(59, 130, 246, 0.08);
  }

  .st-view-density-btn--active {
    border-color: var(--st-border-brand);
    background: linear-gradient(160deg, rgba(219, 234, 254, 0.92), rgba(239, 246, 255, 0.96));
    color: var(--st-brand);
    box-shadow:
      0 12px 22px rgba(59, 130, 246, 0.12),
      inset 0 0 0 1px rgba(147, 197, 253, 0.5);
  }

  .st-view-density-btn-label {
    font-size: 13px;
    font-weight: 700;
  }

  .st-view-density-btn-hint {
    font-size: 11px;
    line-height: 1.5;
    color: var(--st-text-muted);
  }

  .st-view-quick-actions {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
  }

  .st-view-quick-btn {
    display: flex;
    min-height: 72px;
    flex-direction: column;
    justify-content: center;
    gap: 4px;
    padding: 12px 14px;
    border-radius: 16px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    text-align: left;
    transition:
      transform 0.2s ease,
      border-color 0.2s ease,
      background-color 0.2s ease,
      box-shadow 0.2s ease;
  }

  .st-view-quick-btn:hover {
    border-color: var(--st-border-brand);
    background: var(--st-bg-sunken);
    transform: translateY(-1px);
    box-shadow: 0 10px 18px rgba(59, 130, 246, 0.08);
  }

  .st-view-quick-btn--active {
    border-color: var(--st-border-brand);
    background: linear-gradient(160deg, rgba(239, 246, 255, 0.94), rgba(224, 242, 254, 0.92));
    color: var(--st-brand);
    box-shadow:
      0 12px 22px rgba(59, 130, 246, 0.12),
      inset 0 0 0 1px rgba(147, 197, 253, 0.46);
  }

  .st-view-quick-btn-label {
    font-size: 13px;
    font-weight: 700;
  }

  .st-view-quick-btn-hint {
    font-size: 11px;
    line-height: 1.5;
    color: var(--st-text-muted);
  }

  .st-view-scene {
    display: flex;
    min-height: 0;
    flex-direction: column;
    gap: 12px;
    padding: 12px;
    border-radius: 26px;
    border: 1px solid rgba(226, 232, 240, 0.8);
    background:
      radial-gradient(circle at top left, rgba(191, 219, 254, 0.12), transparent 28%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(248, 250, 252, 0.9));
    box-shadow:
      0 18px 34px rgba(15, 23, 42, 0.06),
      inset 0 1px 0 rgba(255, 255, 255, 0.76);
  }

  .st-scene-head {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .st-scene-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4px;
  }

  .st-scene-kicker {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-scene-title {
    margin: 0;
    font-size: 18px;
    font-weight: 700;
    color: var(--st-text-primary);
    letter-spacing: -0.03em;
  }

  .st-scene-desc {
    margin: 0;
    max-width: 760px;
    font-size: 13px;
    line-height: 1.6;
    color: var(--st-text-muted);
  }

  .st-scene-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .st-scene-meta-pill {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid rgba(191, 219, 254, 0.88);
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
  }

  .st-scene-meta--control {
    justify-content: flex-end;
  }

  .st-scene-insight-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .st-scene-strategy-strip {
    display: grid;
    grid-template-columns: minmax(0, 1.05fr) minmax(360px, 1.35fr);
    gap: 10px;
    padding: 14px 16px;
    border-radius: 20px;
    border: 1px solid rgba(226, 232, 240, 0.82);
    background:
      radial-gradient(circle at top right, rgba(191, 219, 254, 0.16), transparent 38%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(248, 250, 252, 0.9));
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-scene-strategy-copy,
  .st-scene-strategy-main {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  .st-scene-strategy-copy {
    gap: 10px;
  }

  .st-scene-strategy-main {
    gap: 10px;
  }

  .st-scene-strategy-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-indigo-light);
    color: var(--st-indigo);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
  }

  .st-scene-strategy-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-scene-strategy-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
    letter-spacing: -0.03em;
  }

  .st-scene-strategy-badge {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-scene-strategy-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.65;
    color: var(--st-text-muted);
  }

  .st-scene-strategy-pills,
  .st-scene-strategy-actions,
  .st-scene-empty-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-scene-strategy-pill,
  .st-scene-empty-pill {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-scene-strategy-pill--primary,
  .st-scene-strategy-pill--filter {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-scene-strategy-pill--search,
  .st-scene-strategy-pill--group {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-scene-strategy-pill--sort {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-scene-strategy-pill--neutral {
    border-color: var(--st-border-strong);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .st-scene-strategy-cards {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .st-scene-strategy-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 6px;
    padding: 14px;
    border-radius: 16px;
    border: 1px solid rgba(226, 232, 240, 0.82);
    background: var(--st-bg-elevated);
  }

  .st-scene-strategy-card-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-scene-strategy-card-value {
    font-size: 16px;
    font-weight: 800;
    line-height: 1.3;
    color: var(--st-text-primary);
  }

  .st-scene-strategy-card-hint {
    font-size: 12px;
    line-height: 1.55;
    color: var(--st-text-muted);
  }

  .st-scene-strategy-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 32px;
    padding: 0 14px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
    transition:
      border-color 0.2s ease,
      background 0.2s ease,
      color 0.2s ease,
      transform 0.2s ease;
  }

  .st-scene-strategy-btn:hover {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    transform: translateY(-1px);
  }

  .st-scene-strategy-btn--primary {
    border-color: var(--st-border-brand);
    background: linear-gradient(135deg, #2b5fd9, #3370ff);
    color: var(--st-bg-surface);
    box-shadow: 0 10px 20px rgba(37, 99, 235, 0.16);
  }

  .st-scene-insight-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 4px;
    padding: 14px 16px;
    border-radius: 18px;
    border: 1px solid rgba(226, 232, 240, 0.86);
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.12), transparent 35%);
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-scene-insight-label {
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-scene-insight-value {
    font-size: 22px;
    font-weight: 700;
    line-height: 1.1;
    color: var(--st-text-primary);
    letter-spacing: -0.04em;
  }

  .st-scene-insight-hint {
    margin: 0;
    font-size: 12px;
    line-height: 1.55;
    color: var(--st-text-muted);
  }

  .st-scene-select-label {
    font-size: 11px;
    font-weight: 700;
    color: var(--st-text-muted);
  }

  .st-scene-select {
    min-height: 34px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.88);
    background: var(--st-bg-elevated);
    padding: 0 12px;
    font-size: 12px;
    color: var(--st-text-secondary);
  }

  .st-scene-body {
    min-height: 0;
    flex: 1;
    border-radius: 22px;
    border: 1px solid rgba(226, 232, 240, 0.72);
    background: var(--st-bg-elevated);
  }

  .st-scene-body--kanban,
  .st-scene-body--gallery,
  .st-scene-body--grouped {
    overflow: auto;
    padding: 12px;
  }

  .st-scene-body--form,
  .st-scene-body--embed {
    overflow: hidden;
    padding: 12px;
  }

  .st-form-scene-shell {
    height: 100%;
    overflow: auto;
    border-radius: 18px;
    background: var(--st-bg-elevated);
  }

  .st-scene-empty {
    display: flex;
    min-height: 220px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    padding: 28px 20px;
    text-align: center;
    color: var(--st-text-muted);
  }

  .st-scene-empty-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    border-radius: 22px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 24px;
    box-shadow:
      0 14px 24px rgba(59, 130, 246, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.82);
  }

  .st-scene-empty-copy {
    display: flex;
    max-width: 420px;
    flex-direction: column;
    gap: 6px;
  }

  .st-scene-empty-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-scene-empty-desc {
    margin: 0;
    font-size: 13px;
    line-height: 1.7;
    color: var(--st-text-muted);
  }

  .st-scene-empty-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 10px;
  }

  .st-scene-inline-empty {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 44px;
    padding: 10px 12px;
    border: 1px dashed rgba(191, 219, 254, 0.92);
    border-radius: 14px;
    background: var(--st-brand-light);
    color: var(--st-text-muted);
    font-size: 12px;
    line-height: 1.5;
  }

  .st-scene-inline-empty-icon {
    color: var(--st-brand);
    font-size: 14px;
  }

  .st-field-panel,
  .st-config-modal,
  .st-drawer {
    border: 1px solid rgba(226, 232, 240, 0.72);
    background: var(--st-bg-elevated);
    box-shadow:
      0 16px 40px rgba(15, 23, 42, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.62);
    backdrop-filter: blur(14px);
  }

  .st-panel-kicker {
    display: inline-flex;
    margin-bottom: 10px;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--st-brand);
  }

  .st-panel-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-panel-title {
    font-size: 24px;
    font-weight: 700;
    line-height: 1.08;
    color: var(--st-text-primary);
    letter-spacing: -0.03em;
  }

  .st-panel-title--drawer {
    font-size: 26px;
    max-width: 360px;
  }

  .st-panel-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    border-radius: 999px;
    padding: 0 12px;
    font-size: 11px;
    font-weight: 700;
    color: var(--st-brand);
    background: var(--st-brand-light);
  }

  .st-panel-badge--viewer {
    color: var(--st-warning);
    background: var(--st-warning-light);
  }

  .st-panel-desc {
    margin-top: 10px;
    font-size: 13px;
    line-height: 1.65;
    color: var(--st-text-muted);
    max-width: 760px;
  }

  .st-panel-metric-card {
    display: flex;
    flex-direction: column;
    gap: 6px;
    border-radius: 20px;
    border: 1px solid rgba(226, 232, 240, 0.82);
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.92));
    padding: 18px;
  }

  .st-panel-metric-label {
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    color: var(--st-text-muted);
    text-transform: uppercase;
  }

  .st-panel-metric-value {
    font-size: 22px;
    font-weight: 700;
    color: var(--st-text-primary);
    letter-spacing: -0.03em;
  }

  .st-panel-metric-hint {
    font-size: 12px;
    line-height: 1.5;
    color: var(--st-text-muted);
  }

  .st-workbench-body {
    padding: 4px 10px 10px;
    gap: 12px;
  }

  .st-field-panel-backdrop {
    position: fixed;
    inset: 0;
    min-height: 100vh;
    min-height: 100svh;
    min-height: 100dvh;
    z-index: 205;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(8px);
  }

  .st-field-panel-backdrop--mobile {
    background: var(--st-bg-overlay);
  }

  .st-field-panel {
    height: 100%;
    max-height: 100%;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .st-field-panel--desktop {
    position: fixed;
    top: 0;
    right: 0;
    bottom: 0;
    width: clamp(260px, 16vw, 360px);
    max-height: 100vh;
    max-height: 100svh;
    max-height: 100dvh;
    z-index: 206;
    border-radius: 0;
  }

  .st-field-panel--mobile {
    position: fixed;
    inset: auto 12px max(12px, env(safe-area-inset-bottom)) 12px;
    width: auto;
    max-height: min(78vh, calc(100dvh - max(20px, env(safe-area-inset-top)) - 24px));
    max-height: min(78svh, calc(100svh - max(20px, env(safe-area-inset-top)) - 24px));
    z-index: 206;
    border-radius: 24px;
    box-shadow: 0 24px 56px rgba(15, 23, 42, 0.24);
  }

  .st-field-panel-head,
  .st-config-modal-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    padding: 22px 22px 18px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
  }

  .st-field-panel-head-main,
  .st-config-modal-head-main,
  .st-drawer-head-main {
    min-width: 0;
    flex: 1;
  }

  .st-panel-close,
  .st-drawer-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    flex-shrink: 0;
    border-radius: 999px;
    color: var(--st-text-muted);
    transition:
      border-color 0.2s ease,
      box-shadow 0.2s ease,
      transform 0.2s ease,
      background 0.2s ease,
      color 0.2s ease;
  }

  .st-panel-close:hover,
  .st-drawer-btn:hover {
    background: var(--st-border-strong);
    color: var(--st-text-primary);
    transform: translateY(-1px);
  }

  .st-drawer-btn {
    width: auto;
    gap: 8px;
    padding: 0 16px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    font-size: 12px;
    font-weight: 700;
    box-shadow: 0 10px 22px rgba(15, 23, 42, 0.08);
  }

  .st-drawer-btn--primary {
    border-color: color-mix(in srgb, var(--st-record-accent, #2b5fd9) 28%, rgba(15, 23, 42, 0));
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--st-record-accent, #2b5fd9) 92%, var(--st-bg-surface) 8%),
      #2b5fd9
    );
    color: var(--st-bg-surface);
    box-shadow: 0 14px 28px color-mix(in srgb, var(--st-record-accent, #2b5fd9) 26%, transparent);
  }

  .st-drawer-btn--primary:hover {
    color: var(--st-bg-surface);
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--st-record-accent, #2b5fd9) 96%, var(--st-bg-surface) 4%),
      #2b5fd9
    );
  }

  .st-drawer-btn--soft {
    background: var(--st-bg-sunken);
  }

  .st-field-panel-summary,
  .st-drawer-summary {
    display: grid;
    gap: 10px;
    padding: 16px 16px 0;
  }

  .st-field-panel-summary {
    grid-template-columns: repeat(auto-fit, minmax(92px, 1fr));
    gap: 8px;
    padding: 12px 14px 0;
  }

  .st-field-panel-summary .st-panel-metric-card {
    gap: 4px;
    min-height: 0;
    padding: 12px 12px 10px;
    border-radius: 16px;
  }

  .st-field-panel-summary .st-panel-metric-label {
    font-size: 10px;
    letter-spacing: 0.04em;
  }

  .st-field-panel-summary .st-panel-metric-value {
    font-size: clamp(16px, 4.2vw, 18px);
    line-height: 1.2;
    overflow-wrap: anywhere;
  }

  .st-field-panel-summary .st-panel-metric-hint {
    font-size: 11px;
    line-height: 1.35;
  }

  .st-field-panel-tools {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 12px 14px 0;
  }

  .st-field-panel-search {
    position: relative;
    display: flex;
    align-items: center;
    min-height: 42px;
    border-radius: 16px;
    border: 1px solid rgba(203, 213, 225, 0.76);
    background: var(--st-bg-elevated);
    padding: 0 12px 0 36px;
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-field-panel-search-icon {
    position: absolute;
    left: 13px;
    top: 50%;
    width: 14px;
    height: 14px;
    transform: translateY(-50%);
    color: var(--st-text-muted);
  }

  .st-field-panel-search-input {
    width: 100%;
    min-width: 0;
    border: none;
    background: transparent;
    color: var(--st-text-primary);
    font-size: 12px;
    line-height: 1.5;
    outline: none;
  }

  .st-field-panel-search-input::placeholder {
    color: var(--st-text-muted);
  }

  .st-field-panel-search-clear {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border-radius: 999px;
    color: var(--st-text-muted);
    transition:
      background 0.2s ease,
      color 0.2s ease;
  }

  .st-field-panel-search-clear:hover {
    background: var(--st-border-strong);
    color: var(--st-text-secondary);
  }

  .st-field-panel-tools-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .st-field-panel-tools-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 600;
  }

  .st-field-panel-tools-text {
    font-size: 11px;
    font-weight: 600;
    color: var(--st-text-muted);
  }
  .st-field-panel-state-rail {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 10px;
    border: 1px solid rgba(203, 213, 225, 0.72);
    border-radius: 16px;
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 42%),
      rgba(248, 250, 252, 0.88);
  }
  .st-field-panel-state-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .st-field-panel-state-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }
  .st-field-panel-state-pill--filter {
    background: var(--st-teal-light);
    color: var(--st-teal);
  }
  .st-field-panel-state-pill--sort {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-field-panel-state-pill--group {
    background: var(--st-ai-accent-light-alt);
    color: var(--st-ai-accent);
  }
  .st-field-panel-state-pill--focus {
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }
  .st-field-panel-state-pill--idle {
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
  }
  .st-field-panel-state-actions {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(84px, 1fr));
    gap: 6px;
  }

  .st-field-panel-focus-card {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 12px;
    border-radius: 16px;
    border: 1px solid rgba(203, 213, 225, 0.74);
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 40%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92));
    box-shadow:
      0 10px 18px rgba(15, 23, 42, 0.035),
      inset 0 1px 0 rgba(255, 255, 255, 0.74);
  }

  .st-field-panel-focus-head,
  .st-field-panel-focus-copy {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-field-panel-focus-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-indigo-light);
    color: var(--st-indigo);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-field-panel-focus-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .st-field-panel-focus-title {
    font-size: 14px;
    font-weight: 800;
    letter-spacing: -0.03em;
    color: var(--st-text-primary);
  }

  .st-field-panel-focus-badge {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-field-panel-focus-badge--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-field-panel-focus-desc {
    margin: 0;
    font-size: 11px;
    line-height: 1.45;
    color: var(--st-text-muted);
  }

  .st-field-panel-focus-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-field-panel-focus-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    border: 1px solid var(--st-border);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-field-panel-focus-pill--sort {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-field-panel-focus-pill--filter {
    border-color: var(--st-teal-border);
    background: var(--st-bg-sunken);
    color: var(--st-teal);
  }

  .st-field-panel-focus-pill--group,
  .st-field-panel-focus-pill--focus {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-field-panel-focus-pill--warn {
    border-color: var(--st-error-light);
    background: var(--st-error-light);
    color: var(--st-error);
  }

  .st-field-panel-focus-actions {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(96px, 1fr));
    gap: 6px;
  }

  .st-field-panel-focus-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    min-height: 30px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    transition:
      transform 0.18s ease,
      border-color 0.18s ease,
      background-color 0.18s ease,
      box-shadow 0.18s ease;
  }

  .st-field-panel-focus-btn:hover {
    transform: translateY(-1px);
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    box-shadow: 0 10px 18px rgba(59, 130, 246, 0.1);
  }

  .st-field-panel-focus-btn--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-field-panel-link-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    min-height: 30px;
    padding: 0 11px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.72);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    transition:
      border-color 0.18s ease,
      background-color 0.18s ease,
      color 0.18s ease,
      transform 0.18s ease;
  }
  .st-field-panel-link-btn:hover {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    transform: translateY(-1px);
  }

  .st-field-panel-list {
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 12px 14px 14px;
  }
  .st-field-section {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .st-field-section-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    width: 100%;
    text-align: left;
  }
  .st-field-section-copy {
    min-width: 0;
  }
  .st-field-section-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
  .st-field-section-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }
  .st-field-section-title {
    margin: 0;
    font-size: 13px;
    font-weight: 700;
    color: var(--st-text-primary);
  }
  .st-field-section-badge {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-bg-hover);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
  }
  .st-field-section-chevron {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 999px;
    color: var(--st-text-muted);
    background: var(--st-bg-hover);
    transition:
      transform 0.2s ease,
      background 0.2s ease,
      color 0.2s ease;
  }
  .st-field-section-head:hover .st-field-section-chevron {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-field-section-chevron--collapsed {
    transform: rotate(-90deg);
  }
  .st-field-section-desc {
    margin: 4px 0 0;
    font-size: 11px;
    line-height: 1.45;
    color: var(--st-text-muted);
  }
  .st-field-section-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .st-field-panel-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    padding: 24px 18px;
    border: 1px dashed rgba(191, 219, 254, 0.9);
    border-radius: 20px;
    background:
      radial-gradient(circle at top, rgba(191, 219, 254, 0.22), transparent 56%),
      rgba(255, 255, 255, 0.88);
    text-align: center;
  }

  .st-field-panel-empty-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border-radius: 14px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 16px;
  }

  .st-field-panel-empty-copy {
    display: flex;
    flex-direction: column;
    gap: 4px;
    max-width: 240px;
  }

  .st-field-panel-empty-title {
    font-size: 14px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-field-panel-empty-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.6;
    color: var(--st-text-muted);
  }

  .st-field-card {
    border: 1px solid rgba(226, 232, 240, 0.76);
    border-radius: 16px;
    background: var(--st-bg-elevated);
    padding: 12px;
    transition:
      transform 0.2s ease,
      box-shadow 0.2s ease,
      border-color 0.2s ease;
  }

  .st-field-card:hover {
    border-color: var(--st-border-strong);
    box-shadow: 0 12px 28px rgba(15, 23, 42, 0.06);
    transform: translateY(-1px);
  }
  .st-field-card--active {
    border-color: var(--st-border-brand);
    background: linear-gradient(180deg, rgba(239, 246, 255, 0.9), rgba(255, 255, 255, 0.92));
    box-shadow:
      0 16px 28px rgba(59, 130, 246, 0.08),
      inset 0 0 0 1px rgba(191, 219, 254, 0.7);
  }

  .st-field-card-head,
  .st-field-card-title-wrap,
  .st-field-card-actions,
  .st-config-section-head,
  .st-drawer-actions {
    display: flex;
    align-items: flex-start;
    gap: 8px;
  }

  .st-field-card-head,
  .st-config-section-head {
    justify-content: space-between;
  }

  .st-field-card-title-wrap {
    min-width: 0;
    flex: 1;
  }

  .st-field-card-drag {
    margin-top: 3px;
    color: var(--st-text-disabled);
    cursor: move;
    font-size: 12px;
  }

  .st-field-card-icon {
    margin-top: 2px;
    color: var(--st-brand);
    font-size: 14px;
  }

  .st-field-card-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-field-card-required {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    border-radius: 999px;
    padding: 0 8px;
    font-size: 10px;
    font-weight: 700;
    color: var(--st-error);
    background: var(--st-error-light);
  }

  .st-field-card-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 4px;
    font-size: 11px;
    color: var(--st-text-muted);
  }
  .st-field-card-state-pill {
    display: inline-flex;
    align-items: center;
    min-height: 20px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 10px;
    font-weight: 700;
  }
  .st-field-card-state-pill--sort {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-field-card-state-pill--filter {
    background: var(--st-teal-light);
    color: var(--st-teal);
  }
  .st-field-card-state-pill--group {
    background: var(--st-ai-accent-light-alt);
    color: var(--st-ai-accent);
  }

  .st-field-card-actions {
    opacity: 0;
    transition: opacity 0.2s ease;
  }

  .st-field-card:hover .st-field-card-actions,
  .st-field-card:focus-within .st-field-card-actions {
    opacity: 1;
  }

  .st-field-card-action,
  .st-config-secondary-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 34px;
    border-radius: 10px;
    padding: 0 10px;
    border: 1px solid rgba(203, 213, 225, 0.9);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
    transition:
      background 0.2s ease,
      color 0.2s ease,
      border-color 0.2s ease;
  }

  .st-field-card-action {
    width: 34px;
    padding: 0;
  }

  .st-field-card-action:hover,
  .st-config-secondary-btn:hover {
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
  }

  .st-field-card-action--danger {
    color: var(--st-error);
  }
  .st-field-card-quickbar {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid rgba(226, 232, 240, 0.72);
  }
  .st-field-card-chip {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 8px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.72);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 10px;
    font-weight: 700;
    transition:
      border-color 0.18s ease,
      background-color 0.18s ease,
      color 0.18s ease,
      transform 0.18s ease;
  }
  .st-field-card-chip:hover {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    transform: translateY(-1px);
  }
  .st-field-card-chip--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-field-card-chip--filter {
    border-color: var(--st-teal-border);
    background: var(--st-teal-light);
    color: var(--st-teal);
  }
  .st-field-card-chip--clear {
    color: var(--st-text-secondary);
  }

  .st-field-panel-foot,
  .st-config-modal-foot {
    display: flex;
    justify-content: flex-end;
    gap: 12px;
    padding: 16px 22px 22px;
    border-top: 1px solid rgba(226, 232, 240, 0.72);
  }

  .st-panel-primary-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 42px;
    border-radius: 14px;
    padding: 0 16px;
    background: linear-gradient(135deg, #1e4fbf, #3370ff);
    color: var(--st-bg-surface);
    font-size: 13px;
    font-weight: 700;
    box-shadow: 0 14px 32px rgba(30, 64, 175, 0.26);
    transition:
      transform 0.2s ease,
      opacity 0.2s ease,
      box-shadow 0.2s ease;
  }

  .st-panel-primary-btn:hover {
    opacity: 0.96;
    transform: translateY(-1px);
    box-shadow: 0 18px 38px rgba(30, 64, 175, 0.32);
  }

  /* 紧凑化：字段管理去卡片化、去说明化 */
  .st-field-panel .st-panel-kicker,
  .st-field-panel .st-panel-desc,
  .st-field-panel-summary,
  .st-field-panel-state-rail,
  .st-field-panel-focus-card,
  .st-field-section-desc,
  .st-field-panel-empty-desc {
    display: none;
  }

  .st-field-panel-head {
    align-items: center;
    padding: 10px 12px 8px;
  }

  .st-field-panel .st-panel-title {
    font-size: 14px;
    line-height: 1.3;
    letter-spacing: 0;
  }

  .st-field-panel .st-panel-badge {
    min-height: 22px;
    padding: 0 8px;
    font-size: 11px;
    font-weight: 600;
  }

  .st-field-panel .st-panel-close {
    width: 32px;
    height: 32px;
  }

  .st-field-panel-tools {
    gap: 6px;
    padding: 8px 12px 0;
  }

  .st-field-panel-search {
    min-height: 34px;
    border-radius: 10px;
    padding: 0 10px 0 32px;
    box-shadow: none;
  }

  .st-field-panel-search-icon {
    left: 10px;
    width: 12px;
    height: 12px;
  }

  .st-field-panel-search-input {
    font-size: 12px;
  }

  .st-field-panel-list {
    gap: 6px;
    padding: 8px 12px 10px;
  }

  .st-field-section {
    gap: 6px;
  }

  .st-field-section-head {
    align-items: center;
  }

  .st-field-section-title {
    font-size: 12px;
    font-weight: 600;
  }

  .st-field-section-badge {
    min-height: 20px;
    padding: 0 8px;
    font-size: 10px;
  }

  .st-field-card {
    border-radius: 10px;
    padding: 8px;
    box-shadow: none;
  }

  .st-field-card:hover {
    transform: none;
    box-shadow: none;
  }

  .st-field-card--active {
    box-shadow: none;
    background: var(--st-brand-light);
  }

  .st-field-card-title {
    font-size: 12px;
    font-weight: 600;
  }

  .st-field-card-meta {
    margin-top: 2px;
    gap: 4px;
    font-size: 10px;
  }

  .st-field-card-actions {
    opacity: 1;
  }

  .st-field-card-action {
    width: 28px;
    min-height: 28px;
    border-radius: 8px;
  }

  .st-field-card-quickbar {
    gap: 4px;
    margin-top: 6px;
    padding-top: 6px;
  }

  .st-field-card-chip {
    min-height: 22px;
    padding: 0 7px;
    font-size: 10px;
  }

  .st-field-panel-foot {
    padding: 8px 12px 10px;
  }

  .st-panel-primary-btn {
    min-height: 34px;
    border-radius: 10px;
    padding: 0 12px;
    font-size: 12px;
    box-shadow: none;
  }

  .st-config-modal-backdrop,
  .st-drawer-backdrop {
    position: fixed;
    inset: 0;
    min-height: 100vh;
    min-height: 100svh;
    min-height: 100dvh;
    z-index: 200;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(10px);
  }

  .st-drawer-backdrop {
    justify-content: flex-end;
    align-items: stretch;
    padding: 20px;
  }

  .st-config-modal {
    width: min(980px, 100%);
    max-height: min(90vh, 880px);
    max-height: min(90svh, 880px);
    max-height: min(90dvh, 880px);
    border-radius: 28px;
    overflow: hidden;
  }

  .st-config-modal-body {
    display: grid;
    grid-template-columns: minmax(0, 1.5fr) minmax(260px, 0.85fr);
    gap: 16px;
    padding: 18px 20px;
  }

  .st-config-form,
  .st-config-aside {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .st-config-section {
    border: 1px solid rgba(226, 232, 240, 0.76);
    border-radius: 18px;
    background: var(--st-bg-elevated);
    padding: 16px;
  }

  .st-config-section-topline {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 10px;
  }

  .st-config-section-kicker {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-indigo-light);
    color: var(--st-indigo);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-config-section-status {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.74);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-config-label {
    display: block;
    font-size: 13px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-config-hint {
    margin-top: 4px;
    margin-bottom: 12px;
    font-size: 12px;
    line-height: 1.55;
    color: var(--st-text-muted);
  }

  .st-config-input,
  .st-config-color-input {
    width: 100%;
    min-height: 44px;
    border: 1px solid rgba(203, 213, 225, 0.86);
    border-radius: 14px;
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    padding: 11px 14px;
    font-size: 14px;
    outline: none;
    transition:
      border-color 0.2s ease,
      box-shadow 0.2s ease,
      background 0.2s ease;
  }

  .st-config-select-shell {
    position: relative;
  }

  .st-config-input--select {
    appearance: none;
    padding-right: 42px;
    cursor: pointer;
  }

  .st-config-select-icon {
    position: absolute;
    top: 50%;
    right: 14px;
    width: 16px;
    height: 16px;
    color: var(--st-text-muted);
    transform: translateY(-50%);
    pointer-events: none;
  }

  .st-config-select-icon svg {
    width: 100%;
    height: 100%;
    display: block;
  }

  .st-config-input:focus,
  .st-config-color-input:focus {
    border-color: var(--st-border-brand);
    box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.12);
    background: var(--st-bg-surface);
  }

  .st-config-option-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
    margin-top: 12px;
  }
  .st-preview-limit-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(72px, 1fr));
    gap: 8px;
  }

  .st-preview-limit-chip {
    min-height: 38px;
    border-radius: 12px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
  }

  .st-preview-limit-chip--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-preview-field-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
    gap: 8px;
    margin-top: 12px;
  }

  .st-preview-field-option {
    display: flex;
    min-width: 0;
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
    padding: 12px;
    border-radius: 16px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    text-align: left;
    transition:
      border-color 0.18s ease,
      background 0.18s ease,
      box-shadow 0.18s ease,
      transform 0.18s ease;
  }

  .st-preview-field-option:hover {
    transform: translateY(-1px);
    border-color: var(--st-border-strong);
    box-shadow: 0 12px 22px rgba(15, 23, 42, 0.05);
  }

  .st-preview-field-option--active {
    border-color: var(--st-border-brand);
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.12), transparent 54%),
      rgba(239, 246, 255, 0.96);
    box-shadow: 0 14px 24px rgba(37, 99, 235, 0.08);
  }

  .st-preview-field-name {
    min-width: 0;
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 700;
  }

  .st-preview-field-meta {
    color: var(--st-text-muted);
    font-size: 11px;
    line-height: 1.5;
  }

  .st-config-option-row {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 58px 34px;
    gap: 10px;
    align-items: center;
  }

  .st-config-color-input {
    padding: 6px;
    cursor: pointer;
  }

  .st-config-preview-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 4px;
  }

  .st-config-preview-tag {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    border-radius: 999px;
    padding: 0 10px;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-brand);
    background: var(--st-brand-light);
  }

  .st-config-preview-tag--soft {
    color: var(--st-text-secondary);
    background: var(--st-bg-sunken);
  }

  .st-grid-surface {
    background: var(--st-bg-elevated);
    backdrop-filter: none;
    border-radius: 0;
    margin: 0;
    border: none;
    box-shadow: none;
    overflow: hidden;
  }

  .st-grid-canvas-head {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    justify-content: space-between;
    gap: 14px;
    padding: 14px 16px 10px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
    background:
      radial-gradient(circle at top left, rgba(191, 219, 254, 0.16), transparent 34%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92));
  }

  .st-grid-canvas-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 5px;
  }

  .st-grid-canvas-kicker {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-grid-canvas-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-grid-canvas-title {
    margin: 0;
    font-size: 22px;
    font-weight: 700;
    letter-spacing: -0.04em;
    color: var(--st-text-primary);
  }

  .st-grid-canvas-badge {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 11px;
    border-radius: 999px;
    border: 1px solid rgba(59, 130, 246, 0.18);
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-grid-canvas-desc {
    margin: 0;
    max-width: 720px;
    font-size: 13px;
    line-height: 1.65;
    color: var(--st-text-muted);
  }

  .st-grid-canvas-side {
    display: flex;
    min-width: 0;
    flex-direction: column;
    align-items: flex-end;
    gap: 10px;
  }

  .st-grid-canvas-pills,
  .st-grid-canvas-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 8px;
  }

  .st-grid-canvas-pill {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid rgba(226, 232, 240, 0.86);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-grid-canvas-pill--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-grid-canvas-pill--group {
    border-color: var(--st-brand-light);
    background: var(--st-indigo-light);
    color: var(--st-brand);
  }

  .st-grid-canvas-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 38px;
    padding: 0 14px;
    border-radius: 12px;
    font-size: 12px;
    font-weight: 700;
    transition:
      transform 0.18s ease,
      box-shadow 0.18s ease,
      background 0.18s ease,
      color 0.18s ease;
  }

  .st-grid-canvas-btn--ghost {
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .st-grid-canvas-btn--ghost:hover {
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
  }

  .st-grid-canvas-btn--primary {
    border: 1px solid rgba(37, 99, 235, 0.18);
    background: linear-gradient(135deg, #2b5fd9, #3370ff);
    color: var(--st-bg-surface);
    box-shadow: 0 12px 24px rgba(37, 99, 235, 0.18);
  }

  .st-grid-canvas-btn--primary:hover {
    transform: translateY(-1px);
    box-shadow: 0 16px 28px rgba(37, 99, 235, 0.22);
  }

  .st-grid-canvas-metrics {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 10px;
    padding: 0 16px 14px;
  }

  .st-grid-canvas-metric {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 4px;
    padding: 14px 16px;
    border-radius: 18px;
    border: 1px solid rgba(226, 232, 240, 0.86);
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.1), transparent 34%);
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-grid-canvas-metric-label {
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-grid-canvas-metric-value {
    font-size: 22px;
    font-weight: 700;
    line-height: 1.05;
    letter-spacing: -0.04em;
    color: var(--st-text-primary);
  }

  .st-grid-canvas-metric-hint {
    margin: 0;
    font-size: 12px;
    line-height: 1.55;
    color: var(--st-text-muted);
  }

  .st-grid-table-shell {
    display: flex;
    flex-direction: column;
    min-height: 0;
    flex: 1;
    margin: 0 6px;
    overflow: hidden;
    border-radius: 12px;
    border: 1px solid rgba(226, 232, 240, 0.88);
    background: var(--st-bg-elevated);
    box-shadow: none;
  }

  .st-grid-workspace-rail {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px 16px;
    padding: 14px 16px 12px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 36%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.9));
  }

  .st-grid-workspace-rail-copy {
    display: flex;
    min-width: min(100%, 360px);
    flex: 1 1 360px;
    flex-direction: column;
    gap: 8px;
  }

  .st-grid-workspace-rail-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.1em;
    text-transform: uppercase;
  }

  .st-grid-workspace-rail-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .st-grid-workspace-rail-title {
    font-size: 16px;
    font-weight: 800;
    letter-spacing: -0.03em;
    color: var(--st-text-primary);
  }

  .st-grid-workspace-rail-badge {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-grid-workspace-rail-badge--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-grid-workspace-rail-desc {
    margin: 0;
    max-width: 760px;
    font-size: 12px;
    line-height: 1.65;
    color: var(--st-text-muted);
  }

  .st-grid-workspace-rail-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-grid-workspace-rail-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-grid-workspace-rail-pill--density {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-grid-workspace-rail-pill--active,
  .st-grid-workspace-rail-pill--sort {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-grid-workspace-rail-pill--group {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-grid-workspace-rail-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 8px;
  }

  .st-grid-workspace-rail-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 34px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid rgba(59, 130, 246, 0.24);
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 12px;
    font-weight: 700;
    transition:
      transform 0.18s ease,
      border-color 0.18s ease,
      background-color 0.18s ease,
      box-shadow 0.18s ease;
  }

  .st-grid-workspace-rail-btn:hover {
    transform: translateY(-1px);
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    box-shadow: 0 10px 18px rgba(59, 130, 246, 0.12);
  }

  .st-grid-workspace-rail-btn--soft {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .st-grid-scroll-surface {
    min-height: 0;
    width: 100%;
    background: var(--st-bg-elevated);
  }

  /* ==================== Toolbar ==================== */
  :deep(.st-toolbar) {
    background: var(--st-bg-elevated);
    backdrop-filter: none;
    border-bottom: 1px solid rgba(226, 232, 240, 0.9);
  }

  :deep(.st-search-input) {
    background: var(--st-bg-elevated);
    border: 1px solid rgba(203, 213, 225, 0.82);
    color: var(--st-text-primary);
    outline: none;
    transition: all 0.2s ease;
  }
  :deep(.st-search-input:focus) {
    background: var(--st-bg-elevated);
    border-color: var(--st-border-strong);
    box-shadow: none;
  }

  /* Tool pills */
  :deep(.st-tool-pill) {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 9px;
    font-size: 12px;
    line-height: 1;
    height: 28px;
    border-radius: 8px;
    color: var(--st-text-muted);
    background: transparent;
    border: 1px solid transparent;
    transition: all 0.2s ease;
    cursor: pointer;
    white-space: nowrap;
  }
  :deep(.st-tool-pill:hover) {
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    border-color: var(--st-border-light);
  }
  :deep(.st-tool-pill:focus-visible) {
    outline: 2px solid var(--color-brandColor, var(--st-brand));
    outline-offset: 2px;
  }

  :deep(.st-tool-pill--active) {
    color: var(--st-text-primary);
    background: var(--st-bg-sunken);
    border-color: var(--st-border);
  }
  :deep(.st-tool-pill--active:hover) {
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    border-color: var(--st-border-strong);
  }

  :deep(.st-tool-pill--ai) {
    background: var(--st-indigo-light);
    color: var(--st-indigo);
    border-color: var(--st-indigo-border);
  }
  :deep(.st-tool-pill--ai:hover) {
    background: var(--st-indigo-light);
    color: var(--st-indigo);
    border-color: var(--st-indigo-border);
  }

  :deep(.st-tool-icon) {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 6px;
    color: var(--st-text-muted);
    cursor: pointer;
    transition: all 0.15s ease;
  }
  :deep(.st-tool-icon:hover:not(:disabled)) {
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  :deep(.st-tool-badge) {
    margin-left: 2px;
    padding: 0 5px;
    font-size: 10px;
    line-height: 16px;
    min-width: 16px;
    text-align: center;
    border-radius: 9999px;
    background: var(--color-brandColor, var(--st-brand));
    color: var(--st-bg-surface);
    font-weight: 600;
  }

  :deep(.st-tool-primary) {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 12px;
    font-size: 12px;
    height: 28px;
    border-radius: 8px;
    background: var(--color-brandColor, var(--st-brand));
    color: var(--st-bg-surface);
    border: none;
    cursor: pointer;
    transition: all 0.2s ease;
    box-shadow: 0 1px 3px var(--st-brand-light);
    white-space: nowrap;
    flex-shrink: 0;
  }
  :deep(.st-tool-primary:hover) {
    opacity: 0.9;
    box-shadow: 0 2px 8px rgba(99, 102, 241, 0.35);
    transform: translateY(-0.5px);
  }
  :deep(.st-tool-primary:focus-visible) {
    outline: 2px solid var(--color-brandColor, var(--st-brand));
    outline-offset: 2px;
  }

  /* ==================== Table Grid ==================== */
  .st-grid {
    font-size: 13px;
    border-spacing: 0;
    background: var(--st-bg-elevated);
  }

  .st-th {
    position: sticky;
    top: 0;
    z-index: 10;
    text-align: left;
    font-size: 11px;
    font-weight: 500;
    letter-spacing: 0;
    text-transform: none;
    padding: 0 6px;
    height: 36px;
    white-space: nowrap;
    color: var(--st-text-secondary);
    background: var(--st-bg-elevated);
    border-bottom: 1px solid rgba(226, 232, 240, 0.9);
    border-right: 1px solid rgba(241, 245, 249, 0.92);
    box-shadow: none;
  }
  .st-th::before {
    display: none;
  }
  .st-th.group\/th:hover {
    background: var(--st-bg-sunken);
  }
  .st-th--active,
  .st-th--grouped {
    background: var(--st-brand-light);
  }
  .st-th-inner {
    display: flex;
    min-height: 36px;
    align-items: center;
    justify-content: space-between;
    gap: 4px;
    padding: 0;
  }
  .st-th-main {
    min-width: 0;
    flex: 1;
    display: flex;
    align-items: center;
    gap: 6px;
  }
  .st-th-title {
    min-width: 0;
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--st-text-primary);
    font-size: 12px;
    font-weight: 600;
  }
  .st-th-actions {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    flex-shrink: 0;
  }
  .st-th-primary-mark,
  .st-th-state-dot {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 5px;
    height: 5px;
    border-radius: 999px;
    flex-shrink: 0;
  }
  .st-th-primary-mark {
    background: var(--st-brand);
  }
  .st-th-state-dot {
    background: var(--st-border);
    opacity: 0.72;
  }
  .st-th-state-pill--sort {
    background: var(--st-brand);
  }
  .st-th-state-pill--filter {
    background: var(--st-teal);
  }
  .st-th-state-pill--group {
    background: var(--st-indigo);
  }
  .st-th-state-pill--required {
    background: var(--st-warning);
  }
  .st-field-icon {
    font-size: 11px;
    color: var(--st-text-muted);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 13px;
    height: 13px;
    flex-shrink: 0;
    background: transparent;
  }
  .st-field-icon--header {
    width: 14px;
    height: 14px;
    font-size: 11px;
  }
  .st-th-rename-input {
    width: 100%;
    min-width: 72px;
    padding: 0;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
    border: none;
    border-bottom: 1px solid var(--st-border-focus);
    background: transparent;
    outline: none;
  }
  .st-th-menu {
    opacity: 0.14;
    flex-shrink: 0;
    padding: 2px 3px;
    border-radius: 4px;
    color: var(--st-text-muted);
    transition:
      opacity 0.1s,
      background 0.1s;
  }
  .group\/th:hover .st-th-menu {
    opacity: 0.76;
  }
  .st-th-menu:hover {
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    box-shadow: none;
  }

  .st-col-resize {
    position: absolute;
    right: 0;
    top: 0;
    width: 8px;
    height: 100%;
    cursor: col-resize;
    background: transparent;
    transition: background 0.15s;
    z-index: 11;
  }
  .st-col-resize:hover,
  .st-col-resize:active {
    background: var(--st-brand-light);
  }
  .st-th {
    position: relative;
  }

  .st-th-checkbox,
  .st-th-rownum {
    text-align: center;
    color: var(--st-text-muted);
    font-weight: 500;
    font-size: 10px;
  }
  .st-th-checkbox,
  .st-td-checkbox {
    position: sticky;
    left: 0;
    z-index: 14;
    width: 36px;
    min-width: 36px;
    max-width: 36px;
    background: var(--st-bg-elevated);
    box-shadow: 1px 0 0 rgba(241, 245, 249, 0.92);
  }
  .st-th-rownum,
  .st-td-rownum {
    position: sticky;
    left: 36px;
    z-index: 13;
    width: 36px;
    min-width: 36px;
    max-width: 36px;
    background: var(--st-bg-elevated);
    box-shadow: 1px 0 0 rgba(241, 245, 249, 0.92);
  }

  .st-th-add {
    text-align: center;
    cursor: pointer;
    transition: background 0.15s ease;
    position: sticky;
    right: 0;
    z-index: 14;
    width: 36px;
    min-width: 36px;
    max-width: 36px;
    background: var(--st-bg-elevated);
    box-shadow: -1px 0 0 rgba(241, 245, 249, 0.92);
  }
  .st-th-add:hover {
    background: var(--st-bg-sunken);
  }

  .st-td {
    padding: 0 6px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.64);
    border-right: 1px solid rgba(241, 245, 249, 0.92);
    color: var(--st-text-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    height: 32px;
    max-height: 32px;
    font-size: 12px;
    vertical-align: middle;
    background: var(--st-bg-elevated);
    transition:
      background 0.12s ease,
      box-shadow 0.12s ease;
  }
  .st-td-primary {
    font-weight: 600;
    color: var(--st-text-primary);
    position: relative;
  }
  .st-td-primary::before {
    display: none;
  }
  .st-td--numeric {
    text-align: right;
  }
  .st-td--temporal {
    color: var(--st-text-secondary);
  }
  .st-td--numeric :deep(.st-cell) {
    justify-content: flex-end;
    text-align: right;
  }
  .st-td--temporal :deep(.st-cell) {
    justify-content: flex-start;
  }
  .st-td-focused {
    position: relative;
    z-index: 4;
    background: var(--st-bg-elevated);
    box-shadow: inset 0 0 0 1px rgba(51, 112, 255, 0.9);
  }

  .st-td-checkbox {
    text-align: center;
  }

  .st-td-rownum {
    text-align: center;
    position: relative;
  }
  .st-rownum {
    font-size: 10px;
    color: var(--st-text-muted);
    font-variant-numeric: tabular-nums;
  }
  .st-row-expand {
    display: none;
    position: absolute;
    inset: 0;
    align-items: center;
    justify-content: center;
    color: var(--st-text-secondary);
    background: var(--st-bg-sunken);
    cursor: pointer;
  }
  .group\/row:hover .st-row-expand {
    display: flex;
  }
  .group\/row:hover .st-rownum {
    display: none;
  }

  .st-td-actions {
    width: 32px;
    min-width: 32px;
    max-width: 32px;
    text-align: center;
    padding: 0;
    position: sticky;
    right: 0;
    z-index: 12;
    background: var(--st-bg-elevated);
    box-shadow: -1px 0 0 rgba(241, 245, 249, 0.92);
  }
  .st-row-actions {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    padding: 0;
    opacity: 0;
    pointer-events: none;
    background: transparent;
    border: none;
    box-shadow: none;
    transform: none;
    transition:
      opacity 0.12s ease,
      background-color 0.12s ease;
  }

  .st-row-action-btn {
    opacity: 0;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 18px;
    height: 18px;
    border-radius: 5px;
    color: var(--st-text-muted);
    transform: none;
    transition:
      opacity 0.12s ease,
      background-color 0.12s ease,
      color 0.12s ease;
  }

  .group\/row:hover .st-row-action-btn,
  .st-row:focus-within .st-row-action-btn {
    opacity: 1;
  }
  .group\/row:hover .st-row-actions,
  .st-row:focus-within .st-row-actions {
    opacity: 1;
    pointer-events: auto;
    background: transparent;
  }

  .st-row-action-btn--ghost {
    color: var(--st-text-muted);
  }

  .st-row-action-btn:hover {
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
  }

  .st-row-action-btn--ghost:hover {
    color: var(--st-text-primary);
  }

  /* Row states */
  .st-row {
    position: relative;
  }

  .st-row::before {
    display: none;
  }

  .st-row:nth-child(even) .st-td {
    background: var(--st-bg-sunken);
  }

  .st-row:hover .st-td {
    background: var(--st-bg-sunken);
  }
  .st-row:hover::before {
    display: none;
  }

  .st-row-selected .st-td {
    background: var(--st-brand-light);
  }
  .st-row-selected:hover .st-td {
    background: var(--st-brand-light);
  }
  .st-row-selected::before {
    display: none;
  }

  .st-row-focused .st-td {
    background: var(--st-bg-sunken);
  }
  .st-row-focused::before {
    display: none;
  }
  .st-row-editing .st-td {
    background: var(--st-brand-light);
  }
  .st-row-editing::before {
    display: none;
  }
  .st-td-editing {
    position: relative;
    z-index: 5;
    background: var(--st-bg-elevated);
    box-shadow: inset 0 0 0 1px var(--st-border-focus);
  }
  .st-group-header-cell {
    padding: 0;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
  }
  .st-group-header-main {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 5px 10px;
    background: var(--st-bg-sunken);
  }
  .st-group-header-copy {
    display: flex;
    min-width: 0;
    flex-direction: row;
    align-items: center;
    gap: 8px;
  }
  .st-group-header-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }
  .st-group-header-chevron {
    color: var(--st-text-muted);
    transition: transform 0.18s ease;
  }
  .st-group-header-chevron--collapsed {
    transform: rotate(-90deg);
  }
  .st-group-header-title {
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }
  .st-group-header-badge,
  .st-group-header-toggle {
    display: inline-flex;
    align-items: center;
    min-height: 18px;
    padding: 0 6px;
    border-radius: 6px;
    font-size: 10px;
    font-weight: 600;
  }
  .st-group-header-badge {
    background: var(--st-border-strong);
    color: var(--st-text-secondary);
  }
  .st-group-header-toggle {
    border: 1px solid rgba(226, 232, 240, 0.82);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }
  .st-group-header-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.55;
    color: var(--st-text-muted);
  }
  .st-group-header:hover .st-group-header-main {
    background: var(--st-bg-sunken);
  }
  .st-group-header:hover .st-group-header-toggle {
    border-color: var(--st-brand-light);
    color: var(--st-text-primary);
  }
  .st-row-add:hover .st-td {
    background: var(--st-bg-body);
  }

  /* Density variants */
  .st-row-compact .st-td {
    height: 28px;
    max-height: 28px;
  }
  .st-row-standard .st-td {
    height: 32px;
    max-height: 32px;
  }
  .st-row-comfortable .st-td {
    height: 40px;
    max-height: 40px;
  }

  /* ==================== Status Bar ==================== */
  .st-status-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    background: var(--st-bg-elevated);
    border-top: 1px solid rgba(226, 232, 240, 0.88);
    padding: 10px 14px;
    border-radius: 0;
  }
  .st-status-bar--active {
    background: var(--st-bg-elevated);
    border-top-color: var(--st-border);
  }
  .st-status-main {
    display: flex;
    flex: 1;
    min-width: 0;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }
  .st-status-mode-pill {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    padding: 0 9px;
    border-radius: 999px;
    border: 1px solid rgba(226, 232, 240, 0.9);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0;
    text-transform: none;
  }
  .st-status-inline-title {
    font-size: 13px;
    color: var(--st-text-primary);
    font-weight: 600;
  }
  .st-status-inline-meta {
    font-size: 11px;
    color: var(--st-text-muted);
  }
  .st-status-inline-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  .st-status-selection-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 9px;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
    border: 1px solid rgba(226, 232, 240, 0.92);
  }
  .st-status-selection-pill--count {
    color: var(--st-brand);
    background: var(--st-brand-light);
  }
  .st-status-selection-pill--filter {
    color: var(--st-teal);
    background: var(--st-teal-light);
  }
  .st-status-selection-pill--sort {
    color: var(--st-brand);
    background: var(--st-brand-light);
  }
  .st-status-selection-pill--group {
    color: var(--st-ai-accent);
    background: var(--st-ai-accent-light-alt);
  }
  .st-status-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex-wrap: wrap;
    gap: 8px;
  }
  .st-status-action-groups {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }
  .st-status-delete-btn {
    min-height: 32px;
    padding: 0 12px;
    border-radius: 10px;
    font-weight: 600;
    transition:
      border-color 0.18s ease,
      background-color 0.18s ease;
  }
  .st-status-delete-btn {
    border: 1px solid rgba(254, 205, 211, 0.96);
    background: var(--st-error-light);
    color: var(--st-error);
  }
  .st-status-delete-btn:hover {
    background: var(--st-error-light);
  }
  .st-status-secondary-btn {
    min-height: 32px;
    padding: 0 12px;
    border-radius: 10px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    border: 1px solid rgba(226, 232, 240, 0.96);
  }
  .st-status-secondary-btn:hover {
    border-color: var(--st-brand-light);
    color: var(--st-text-primary);
  }
  .st-status-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }
  .st-status-ghost-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 30px;
    padding: 0 12px;
    border-radius: 10px;
    border: 1px solid rgba(226, 232, 240, 0.96);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
    transition:
      border-color 0.18s ease,
      background-color 0.18s ease,
      color 0.18s ease,
      transform 0.18s ease;
  }
  .st-status-ghost-btn:hover {
    border-color: var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    transform: none;
  }
  .st-status-ghost-btn--primary {
    border-color: var(--st-brand-light);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-status-meta-pill {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 9px;
    border-radius: 999px;
    border: 1px solid rgba(226, 232, 240, 0.88);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
  }

  .st-grid-empty-row .st-grid-empty-cell {
    padding: 24px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.62);
  }
  .st-grid-empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    padding: 28px 24px;
    border: 1px solid rgba(191, 219, 254, 0.5);
    border-radius: 24px;
    background:
      radial-gradient(circle at top, rgba(191, 219, 254, 0.24), transparent 52%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.9));
    text-align: center;
  }
  .st-grid-empty-state--compact {
    max-width: 420px;
    margin: 0 auto;
  }
  .st-grid-empty-icon {
    display: inline-flex;
    width: 56px;
    height: 56px;
    align-items: center;
    justify-content: center;
    border-radius: 18px;
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-grid-empty-copy {
    max-width: 440px;
  }
  .st-grid-empty-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
  }
  .st-grid-empty-desc {
    margin: 6px 0 0;
    font-size: 13px;
    line-height: 1.6;
    color: var(--st-text-muted);
  }
  .st-grid-empty-pills {
    justify-content: center;
  }
  .st-grid-empty-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 10px;
  }
  .st-grid-empty-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 38px;
    padding: 0 14px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }
  .st-grid-empty-btn--primary {
    border-color: var(--st-border-brand);
    background: linear-gradient(135deg, #2b5fd9, #3370ff);
    color: var(--st-bg-surface);
    box-shadow: 0 12px 24px rgba(37, 99, 235, 0.2);
  }
  .st-view-empty {
    padding: 20px 0 12px;
  }

  /* ==================== Custom Scrollbar ==================== */
  .st-grid-surface ::-webkit-scrollbar {
    width: 6px;
    height: 6px;
  }
  .st-grid-surface ::-webkit-scrollbar-track {
    background: transparent;
  }
  .st-grid-surface ::-webkit-scrollbar-thumb {
    background: var(--st-text-muted);
    border-radius: 3px;
  }
  .st-grid-surface ::-webkit-scrollbar-thumb:hover {
    background: var(--st-text-secondary);
  }

  /* ==================== Kanban ==================== */
  .st-kanban-lanes {
    display: flex;
    gap: 14px;
    min-width: max-content;
    height: 100%;
  }
  .st-record-card {
    position: relative;
    overflow: hidden;
    border: 1px solid rgba(226, 232, 240, 0.88);
    border-radius: 18px;
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.97), rgba(248, 250, 252, 0.94)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 44%);
    cursor: pointer;
    transition:
      border-color 0.18s ease,
      box-shadow 0.18s ease,
      transform 0.18s ease;
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }
  .st-record-card:hover {
    border-color: var(--st-border-brand);
    box-shadow: 0 18px 30px rgba(15, 23, 42, 0.08);
    transform: translateY(-2px);
  }
  .st-record-card-accent {
    width: 100%;
    height: 3px;
    opacity: 0.7;
  }
  .st-record-card-accent--soft {
    opacity: 0.82;
  }
  .st-record-card-body {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 14px;
  }
  .st-record-card-title {
    color: var(--st-text-primary);
    font-size: 14px;
    font-weight: 700;
    line-height: 1.5;
  }
  .st-record-card-meta-list {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  .st-record-card-meta-row {
    display: grid;
    grid-template-columns: 64px minmax(0, 1fr);
    gap: 10px;
    align-items: start;
    font-size: 11.5px;
  }
  .st-record-card-meta-label,
  .st-record-card-date,
  .st-record-card-empty {
    color: var(--st-text-muted);
  }
  .st-record-card-meta-label {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .st-record-card-meta-value {
    color: var(--st-text-secondary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .st-record-card-empty {
    font-size: 11.5px;
  }
  .st-record-card-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding-top: 10px;
    border-top: 1px solid rgba(226, 232, 240, 0.88);
  }
  .st-record-card-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }
  .st-record-card-date {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    font-size: 11px;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-weight: 700;
    white-space: nowrap;
  }
  .st-record-card-date--muted {
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
  }
  .st-record-card-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 28px;
    min-height: 28px;
    border-radius: 8px;
    padding: 2px 8px;
    color: var(--st-text-muted);
    transition:
      color 0.15s ease,
      background 0.15s ease;
  }
  .st-record-card-action--ghost {
    min-width: auto;
    min-height: 24px;
    padding: 0 10px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    border-radius: 999px;
    background: var(--st-bg-sunken);
    font-size: 11px;
    font-weight: 700;
    color: var(--st-text-secondary);
  }
  .st-record-card-action:hover {
    color: var(--st-error);
    background: var(--st-bg-sunken);
  }
  .st-record-card-action--ghost:hover {
    color: var(--st-brand);
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
  }
  .st-record-card-action--danger:hover {
    color: var(--st-error);
    background: var(--st-error-light);
  }
  .st-record-card--kanban {
    border-radius: 16px;
  }
  .st-record-card--gallery {
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94)),
      radial-gradient(circle at top right, rgba(14, 165, 233, 0.08), transparent 42%);
  }
  .st-record-card--grouped {
    min-height: 172px;
  }
  .kanban-column,
  .st-kanban-column {
    width: 280px;
    min-width: 280px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-body);
    scroll-snap-align: start;
  }
  .st-kanban-column-body {
    flex: 1;
    overflow-y: auto;
    padding: 4px 4px 4px;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .kb-col-header-left {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }
  .kb-col-name {
    font-size: 13px;
    font-weight: 500;
    color: var(--st-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .kb-col-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 10px 12px;
    border-bottom: 2px solid var(--kb-color, var(--st-text-muted));
  }
  .kb-col-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
  }
  .kb-col-count {
    font-size: 11px;
    font-weight: 600;
    color: var(--st-text-muted);
    background: var(--st-border);
    padding: 1px 7px;
    border-radius: 10px;
    line-height: 18px;
  }
  .kb-add-btn {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 7px;
    font-size: 12px;
    color: var(--st-text-muted);
    border-radius: 6px;
    border: 1px dashed var(--st-text-disabled);
    transition: all 0.15s;
    cursor: pointer;
  }
  .kb-add-btn:hover {
    color: var(--color-brandColor, var(--st-brand));
    border-color: var(--color-brandColor, var(--st-brand));
    background: var(--st-brand-light);
  }
  .st-kb-scroll::-webkit-scrollbar {
    width: 4px;
  }
  .st-kb-scroll::-webkit-scrollbar-thumb {
    background: var(--st-text-disabled);
    border-radius: 2px;
  }

  /* ==================== Grouped ==================== */
  .st-group-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }
  .st-group-section {
    overflow: hidden;
    border: 1px solid rgba(226, 232, 240, 0.82);
    border-radius: 22px;
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 42%);
    box-shadow:
      0 16px 30px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }
  .st-group-head {
    display: flex;
    width: 100%;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 16px 18px;
    background: var(--st-bg-sunken);
    text-align: left;
  }
  .st-group-head-copy {
    display: flex;
    min-width: 0;
    align-items: center;
    gap: 12px;
  }
  .st-group-chevron {
    color: var(--st-text-muted);
    font-size: 11px;
    transition: transform 0.16s ease;
  }
  .st-group-chevron--collapsed {
    transform: rotate(-90deg);
  }
  .st-group-head-text {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 4px;
  }
  .st-group-head-label {
    color: var(--st-text-primary);
    font-size: 14px;
    font-weight: 700;
  }
  .st-group-head-desc {
    color: var(--st-text-muted);
    font-size: 12px;
  }
  .st-group-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 34px;
    min-height: 28px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-border-strong);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }
  .st-group-cards {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 14px;
    padding: 16px;
  }
  .st-group-card-body {
    display: flex;
    flex: 1;
    flex-direction: column;
  }
  .st-group-card-footer {
    margin-top: auto;
  }
  .st-gallery-card-body {
    min-height: 220px;
  }
  .st-gallery-card-top {
    display: flex;
    align-items: flex-start;
  }
  .st-gallery-card-title {
    line-height: 1.55;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }
  .st-gallery-card-meta-list {
    gap: 8px;
  }
  .st-gallery-card-meta-value {
    line-height: 1.6;
  }
  .st-gallery-card-footer {
    margin-top: auto;
  }

  /* ==================== Record Drawer ==================== */
  .st-drawer {
    position: relative;
    width: min(620px, 100%);
    max-width: 100vw;
    max-height: calc(100vh - 40px);
    max-height: calc(100svh - 40px);
    max-height: calc(100dvh - 40px);
    border-radius: 28px;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .st-drawer-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    padding: 22px 22px 18px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.12), transparent 38%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94));
  }

  .st-drawer-body {
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 18px;
    padding: 16px 22px 22px;
  }

  .st-drawer-head-topline {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .st-drawer-head-accent {
    width: 12px;
    height: 12px;
    border-radius: 999px;
    box-shadow:
      0 0 0 4px rgba(191, 219, 254, 0.5),
      0 10px 18px rgba(59, 130, 246, 0.18);
  }
  .st-drawer-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 14px;
  }
  .st-drawer-meta-pill {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 11px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }
  .st-drawer-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 10px;
  }
  .st-drawer-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 42px;
    padding: 0 14px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
    transition:
      transform 0.18s ease,
      border-color 0.18s ease,
      background-color 0.18s ease,
      box-shadow 0.18s ease,
      color 0.18s ease;
  }
  .st-drawer-btn:hover {
    transform: translateY(-1px);
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    box-shadow: 0 12px 22px rgba(59, 130, 246, 0.12);
  }
  .st-drawer-btn--primary {
    border-color: var(--st-border-brand);
    background: linear-gradient(135deg, #2b5fd9, #3370ff);
    color: var(--st-bg-surface);
    box-shadow: 0 14px 28px rgba(37, 99, 235, 0.22);
  }
  .st-drawer-btn--primary:hover {
    color: var(--st-bg-surface);
    box-shadow: 0 18px 32px rgba(37, 99, 235, 0.26);
  }
  .st-drawer-summary-shell {
    position: sticky;
    top: -16px;
    z-index: 2;
    display: grid;
    grid-template-columns: minmax(0, 1.2fr) minmax(240px, 0.9fr);
    gap: 12px;
    padding: 0 0 4px;
    background: linear-gradient(
      180deg,
      rgba(248, 250, 252, 0.96),
      rgba(248, 250, 252, 0.9) 84%,
      transparent
    );
    backdrop-filter: blur(10px);
  }
  .st-drawer-spotlight {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 18px;
    border-radius: 24px;
    border: 1px solid rgba(191, 219, 254, 0.72);
    background:
      radial-gradient(circle at top left, rgba(191, 219, 254, 0.32), transparent 40%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(239, 246, 255, 0.9));
    box-shadow:
      0 18px 34px rgba(37, 99, 235, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.74);
  }
  .st-drawer-spotlight-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }
  .st-drawer-spotlight-kicker,
  .st-drawer-section-kicker {
    display: inline-flex;
    align-items: center;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--st-brand);
  }
  .st-drawer-spotlight-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 11px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }
  .st-drawer-spotlight-title {
    font-size: 18px;
    line-height: 1.3;
    letter-spacing: -0.03em;
    color: var(--st-text-primary);
  }
  .st-drawer-spotlight-desc,
  .st-drawer-section-desc {
    margin: 0;
    font-size: 13px;
    line-height: 1.65;
    color: var(--st-text-muted);
  }
  .st-drawer-context-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .st-drawer-context-pill,
  .st-drawer-field-meta-pill,
  .st-drawer-section-badge {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(203, 213, 225, 0.72);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }
  .st-drawer-context-pill--active,
  .st-drawer-field-meta-pill--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-drawer-context-pill--filter {
    border-color: var(--st-teal-border);
    background: var(--st-bg-sunken);
    color: var(--st-teal);
  }
  .st-drawer-context-pill--sort {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }
  .st-drawer-context-pill--group {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }
  .st-drawer-context-pill--muted,
  .st-drawer-field-meta-pill--muted {
    color: var(--st-text-muted);
    background: var(--st-bg-sunken);
  }
  .st-drawer-field-meta-pill--warn {
    border-color: var(--st-warning-light);
    background: var(--st-warning-light);
    color: var(--st-warning);
  }
  .st-drawer-progress {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .st-drawer-progress-copy {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }
  .st-drawer-progress-label {
    font-size: 12px;
    font-weight: 700;
    color: var(--st-text-secondary);
  }
  .st-drawer-progress-value {
    font-size: 12px;
    font-weight: 700;
    color: var(--st-brand);
  }
  .st-drawer-progress-track {
    position: relative;
    height: 10px;
    overflow: hidden;
    border-radius: 999px;
    background: var(--st-brand-light);
  }
  .st-drawer-progress-bar {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: linear-gradient(90deg, #3370ff, #6690ff);
    box-shadow: 0 10px 18px rgba(59, 130, 246, 0.2);
  }
  .st-drawer-summary {
    display: grid;
    grid-template-columns: repeat(1, minmax(0, 1fr));
    gap: 10px;
    padding: 0;
  }
  .st-drawer-sections {
    display: flex;
    flex-direction: column;
    gap: 18px;
  }
  .st-drawer-section {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  .st-drawer-section-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    padding: 0 2px;
  }
  .st-drawer-section-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 6px;
  }
  .st-drawer-section-badge {
    flex-shrink: 0;
  }
  .st-drawer-field-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  .st-drawer-field {
    display: grid;
    grid-template-columns: minmax(150px, 180px) minmax(0, 1fr);
    gap: 16px;
    padding: 16px;
    border: 1px solid rgba(226, 232, 240, 0.78);
    border-radius: 20px;
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.9)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.04), transparent 38%);
    box-shadow:
      0 12px 24px rgba(15, 23, 42, 0.04),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }
  .st-drawer-field--empty {
    border-style: dashed;
    background:
      linear-gradient(180deg, rgba(248, 250, 252, 0.96), rgba(241, 245, 249, 0.88)),
      radial-gradient(circle at top left, rgba(148, 163, 184, 0.08), transparent 42%);
  }
  .st-drawer-field-label {
    display: flex;
    flex-direction: column;
    gap: 10px;
    min-width: 0;
    color: var(--st-text-muted);
  }
  .st-drawer-field-title-row {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    font-weight: 700;
    color: var(--st-text-primary);
  }
  .st-drawer-field-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 12px;
  }
  .st-drawer-field-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .st-drawer-field-value {
    min-width: 0;
    min-height: 72px;
    display: flex;
    align-items: center;
    padding: 14px 16px;
    border-radius: 16px;
    border: 1px solid rgba(226, 232, 240, 0.72);
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
    overflow-wrap: anywhere;
    word-break: break-word;
  }
  .st-drawer-field-value--empty {
    border-style: dashed;
    background: var(--st-bg-sunken);
  }
  .st-drawer-empty-value {
    font-size: 13px;
    line-height: 1.6;
    color: var(--st-text-muted);
  }

  /* Drawer transition */
  .st-drawer-enter-active,
  .st-drawer-leave-active {
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  }
  .st-drawer-enter-active .st-drawer,
  .st-drawer-leave-active .st-drawer {
    transition: transform 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  }
  .st-drawer-enter-from,
  .st-drawer-leave-to {
    background: transparent;
  }
  .st-drawer-enter-from .st-drawer {
    transform: translateX(36px);
    opacity: 0;
  }
  .st-drawer-leave-to .st-drawer {
    transform: translateX(36px);
    opacity: 0;
  }

  :deep(.st-sheet-head),
  :deep(.st-format-head) {
    border-bottom-color: var(--st-border);
    background:
      radial-gradient(circle at top left, rgba(191, 219, 254, 0.2), transparent 42%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94));
  }
  :deep(.st-sheet-body),
  :deep(.st-format-body) {
    background: transparent;
  }
  @media (max-width: 1024px) {
    .st-workspace-shell {
      padding: 8px 10px 10px;
    }
    .st-workspace-overview {
      padding: 14px;
      border-radius: 24px;
    }
    .st-workspace-mini-stats {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }
    .st-workspace-metrics {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
    .st-view-command-bar {
      flex-direction: column;
      align-items: stretch;
    }
    .st-view-command-actions {
      justify-content: flex-start;
    }
    .st-workspace-recipe-cards {
      grid-template-columns: 1fr;
    }
    .st-scene-insight-grid,
    .st-scene-strategy-cards {
      grid-template-columns: 1fr;
    }
    .st-view-rail-highlights,
    .st-view-rail-controls {
      grid-template-columns: 1fr;
    }
    .st-group-cards {
      grid-template-columns: 1fr;
    }
    .kanban-column {
      width: 250px;
      min-width: 250px;
    }
    .st-gallery-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
    .st-grid-canvas-head {
      padding: 12px 14px 8px;
    }
    .st-grid-canvas-side {
      width: 100%;
      align-items: flex-start;
    }
    .st-grid-canvas-pills,
    .st-grid-canvas-actions {
      justify-content: flex-start;
    }
    .st-th-actions {
      padding-left: 0;
    }
    .st-grid-workspace-rail {
      padding: 12px 14px 10px;
    }
    .st-grid-workspace-rail-actions {
      justify-content: flex-start;
    }
    .st-workspace-recipe-actions {
      width: 100%;
    }
    .st-workspace-recipe-btn {
      width: 100%;
    }
    .st-scene-strategy-actions {
      width: 100%;
    }
    .st-scene-strategy-btn {
      width: 100%;
    }
    .st-preview-field-grid {
      grid-template-columns: 1fr;
    }
    .st-mobile-workbench-entry {
      display: flex;
      gap: 8px;
      padding: 6px 12px 4px;
      align-items: center;
    }

    .st-entry-tip {
      margin: 8px 12px 0;
      padding: 12px 14px;
      flex-direction: column;
      align-items: stretch;
    }

    .st-entry-tip-actions {
      width: 100%;
      justify-content: flex-start;
    }

    .st-mobile-entry-btn {
      display: flex;
      align-items: center;
      gap: 10px;
      flex: 1;
      border-radius: 16px;
      padding: 8px 12px;
      border: 1px solid rgba(191, 219, 254, 0.72);
      background: linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(239, 246, 255, 0.9));
      font-size: 12px;
      font-weight: 600;
      position: relative;
      box-shadow: 0 14px 24px rgba(15, 23, 42, 0.06);
    }

    .st-mobile-entry-btn--primary {
      color: var(--st-brand);
    }

    .st-mobile-entry-copy {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
      gap: 2px;
    }

    .st-mobile-entry-label {
      font-size: 10px;
      color: var(--st-text-muted);
      letter-spacing: 0.1em;
      text-transform: uppercase;
    }

    .st-mobile-entry-value {
      font-size: 12px;
      color: var(--st-text-primary);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .st-mobile-entry-add {
      margin-left: auto;
      width: 42px;
      height: 42px;
      border-radius: 14px;
      border: 1px solid rgba(59, 130, 246, 0.28);
      background: linear-gradient(135deg, rgba(59, 130, 246, 0.14), rgba(14, 165, 233, 0.08));
      color: var(--st-brand);
      box-shadow: 0 12px 22px rgba(37, 99, 235, 0.1);
    }

    .st-mobile-entry-add:hover {
      background: linear-gradient(135deg, rgba(59, 130, 246, 0.2), rgba(14, 165, 233, 0.12));
    }

    .st-mobile-entry-add:focus-visible {
      outline: 2px solid rgba(59, 130, 246, 0.6);
      outline-offset: 2px;
    }

    .st-workbench-footer {
      display: flex;
      flex-direction: column;
      gap: 6px;
      padding: 0;
      background: transparent;
      border-top: none;
    }

    .st-summary-bar {
      border-radius: 12px;
      padding: 4px 10px;
      background: var(--st-bg-sunken);
    }

    .st-workbench-body {
      flex-direction: column;
      padding: 4px 8px 10px;
      gap: 10px;
    }

    .st-grid-surface {
      margin: 0;
    }

    .st-td-rownum {
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .st-rownum {
      display: none;
    }

    .st-row-expand {
      display: inline-flex;
      position: static;
      inset: auto;
      width: 26px;
      height: 26px;
      border-radius: 9999px;
      background: var(--st-brand-light);
      color: var(--color-brandColor, var(--st-brand));
    }

    .st-td-actions {
      width: 48px;
    }

    .st-row-action-btn {
      opacity: 1;
      width: 26px;
      height: 26px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      border-radius: 9999px;
    }

    .st-config-modal-body {
      grid-template-columns: 1fr;
    }

    .st-drawer-summary-shell {
      grid-template-columns: 1fr;
      top: -12px;
    }

    .st-field-card-actions {
      opacity: 1;
    }
  }

  @media (max-width: 768px) {
    .st-workspace-shell {
      gap: 10px;
      padding-left: 8px;
      padding-right: 8px;
      padding-top: 6px;
      padding-bottom: 8px;
    }
    .st-workspace-overview {
      gap: 10px;
      padding: 12px;
      border-radius: 22px;
    }
    .st-workspace-mini-stats {
      grid-template-columns: 1fr;
    }
    .st-workspace-title {
      font-size: 28px;
    }
    .st-workspace-metrics {
      grid-template-columns: 1fr;
    }
    .st-view-command-bar {
      flex-direction: column;
      align-items: stretch;
    }
    .st-view-command-actions {
      justify-content: flex-start;
    }
    .st-view-command-btn {
      flex: 1 1 calc(50% - 4px);
    }
    .st-view-rail {
      padding: 12px;
      border-radius: 22px;
    }
    .st-view-rail-highlights,
    .st-view-rail-controls,
    .st-view-density-switch,
    .st-view-quick-actions {
      grid-template-columns: 1fr;
    }
    .st-grid-canvas-title {
      font-size: 20px;
    }
    .st-grid-canvas-actions {
      width: 100%;
    }
    .st-grid-canvas-btn {
      flex: 1 1 0;
    }
    .st-grid-workspace-rail {
      gap: 10px;
      padding: 12px;
    }
    .st-grid-workspace-rail-copy,
    .st-grid-workspace-rail-actions,
    .st-status-action-groups,
    .st-status-action-group,
    .st-field-panel-focus-actions {
      width: 100%;
    }
    .st-grid-workspace-rail-actions,
    .st-status-action-groups,
    .st-status-action-group,
    .st-field-panel-focus-actions {
      justify-content: flex-start;
    }
    .st-grid-workspace-rail-btn,
    .st-field-panel-focus-btn {
      flex: 1 1 calc(50% - 4px);
    }
    .st-grid-table-shell {
      margin: 0 6px;
      border-radius: 18px;
    }
    .st-workspace-metric-card {
      min-height: 96px;
    }
    .st-workbench-body {
      padding-left: 10px;
      padding-right: 10px;
    }

    .st-mobile-workbench-entry {
      padding-left: 10px;
      padding-right: 10px;
      grid-template-columns: 1fr;
      gap: 6px;
    }

    .st-workbench-body {
      gap: 8px;
      padding-left: 8px;
      padding-right: 8px;
      padding-top: 4px;
      padding-bottom: 8px;
    }

    .st-status-bar {
      align-items: stretch;
      flex-wrap: wrap;
      gap: 8px;
      padding-top: 10px;
      padding-bottom: 10px;
    }

    .st-status-main,
    .st-status-selection {
      width: 100%;
      flex-wrap: wrap;
      gap: 8px;
    }

    .st-status-actions {
      width: 100%;
      justify-content: flex-start;
    }

    .st-status-selection {
      padding: 8px 10px;
    }

    .st-status-delete-btn {
      min-height: 32px;
      margin-left: 0;
    }

    .st-status-meta {
      width: 100%;
    }

    .st-grid-surface {
      margin: 0 0 6px;
      border-radius: 10px;
    }
    .st-scene-body--kanban {
      overflow-x: auto;
      overflow-y: hidden;
      scroll-snap-type: x proximity;
      -webkit-overflow-scrolling: touch;
    }
    .st-kanban-lanes {
      gap: 10px;
      padding-bottom: 4px;
    }
    .kanban-column {
      width: min(78vw, 240px);
      min-width: min(78vw, 240px);
    }
    .st-gallery-grid {
      grid-template-columns: 1fr;
    }
    .st-gallery-card-body {
      min-height: auto;
    }
    .st-gallery-card-top {
      gap: 8px;
    }
    .st-record-card-body,
    .st-group-card-body {
      gap: 10px;
      padding: 12px;
    }
    .st-record-card-meta-row {
      grid-template-columns: 1fr;
      gap: 4px;
    }
    .st-record-card-meta-value {
      white-space: normal;
      overflow-wrap: anywhere;
    }
    .st-record-card-action--danger {
      opacity: 1;
      min-width: 32px;
      min-height: 32px;
    }
    .st-record-card-action--ghost {
      min-height: 28px;
    }

    .st-summary-bar {
      display: none;
    }

    .st-field-panel,
    .st-config-modal,
    .st-drawer {
      border-radius: 22px;
    }

    .st-field-panel-summary {
      grid-template-columns: repeat(auto-fit, minmax(88px, 1fr));
      padding-left: 12px;
      padding-right: 12px;
    }

    .st-field-panel-summary .st-panel-metric-card {
      padding: 10px 10px 9px;
      border-radius: 14px;
    }

    .st-field-panel-tools {
      padding-left: 12px;
      padding-right: 12px;
    }

    .st-field-panel-state-actions,
    .st-field-panel-focus-actions {
      grid-template-columns: repeat(auto-fit, minmax(84px, 1fr));
    }

    .st-field-card-actions {
      opacity: 1;
    }

    .st-preview-limit-grid {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }

    .st-config-modal {
      width: 100%;
    }

    .st-config-modal-body {
      grid-template-columns: 1fr;
      gap: 12px;
      padding: 14px 16px;
    }

    .st-config-aside {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
    }

    .st-config-section {
      padding: 14px;
      border-radius: 16px;
    }

    .st-config-modal-backdrop,
    .st-drawer-backdrop {
      padding: 12px;
    }

    .st-drawer {
      width: 100%;
      max-height: calc(100vh - 24px);
      max-height: calc(100svh - 24px);
      max-height: calc(100dvh - 24px);
    }

    .st-drawer-field {
      grid-template-columns: 1fr;
      gap: 10px;
      padding: 14px;
    }

    .st-drawer-field-label {
      width: auto;
      padding-top: 0;
    }

    .st-drawer-field-value {
      width: 100%;
      align-items: flex-start;
    }

    .st-drawer-header {
      flex-direction: column;
      align-items: stretch;
      gap: 14px;
    }

    .st-drawer-actions {
      width: 100%;
      justify-content: flex-start;
    }

    .st-drawer-btn {
      flex: 1 1 calc(50% - 5px);
    }

    .st-drawer-summary-shell {
      top: -10px;
      gap: 10px;
    }
    .st-group-head {
      padding: 14px;
    }
    .st-group-card {
      min-height: auto;
    }
    .st-group-card-top {
      flex-direction: column;
      align-items: flex-start;
    }

    .st-drawer-spotlight,
    .st-drawer-summary .st-panel-metric-card {
      padding: 16px;
    }

    .st-drawer-meta {
      margin-top: 12px;
    }

    .st-drawer-header,
    .st-config-modal-head,
    .st-config-modal-foot,
    .st-field-panel-foot {
      padding-left: 16px;
      padding-right: 16px;
    }

    .st-drawer-body,
    .st-config-modal-body,
    .st-field-panel-list {
      padding-left: 16px;
      padding-right: 16px;
    }

    .st-field-panel-backdrop--mobile {
      z-index: 209;
    }

    .st-field-panel--mobile {
      inset: auto 10px max(10px, env(safe-area-inset-bottom)) 10px;
      max-height: min(82vh, calc(100dvh - max(20px, env(safe-area-inset-top)) - 20px));
      max-height: min(82svh, calc(100svh - max(20px, env(safe-area-inset-top)) - 20px));
      border-radius: 22px;
    }
  }

  /* ==================== Skeleton Shimmer ==================== */
  .st-detail-loading-overlay {
    position: absolute;
    inset: 0;
    z-index: 50;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-overlay-light, rgba(255,255,255,0.8));
    backdrop-filter: blur(4px);
  }
  .dark .st-detail-loading-overlay {
    background: rgba(15, 23, 42, 0.8);
  }
  .st-skel-toolbar {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    border-bottom: 1px solid var(--st-border-light);
  }
  .st-skel-body {
    flex: 1;
    padding: 8px 16px 0;
  }
  .st-skel-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 12px 0;
    border-bottom: 1px solid var(--st-border-light);
  }
  .st-skel-spacer { flex: 1; }
  .st-skel--xs  { height: 14px; border-radius: 3px; }
  .st-skel--sm  { height: 16px; border-radius: 3px; }
  .st-skel--md  { height: 28px; border-radius: 8px; }
  .st-skel--sq  { width: 14px; height: 14px; border-radius: 3px; }
  .st-skel--pill { height: 20px; border-radius: 999px; }
  .st-skel--w14 { width: 56px; }
  .st-skel--w16 { width: 64px; }
  .st-skel--w20 { width: 80px; }
  .st-skel--w24 { width: 96px; }
  .st-skel--w48 { width: 192px; }
  .st-skel {
    background: linear-gradient(
      90deg,
      var(--st-border) 25%,
      var(--st-bg-sunken) 50%,
      var(--st-border) 75%
    );
    background-size: 200% 100%;
    animation: st-shimmer 1.5s ease-in-out infinite;
  }
  @keyframes st-shimmer {
    0% {
      background-position: 200% 0;
    }
    100% {
      background-position: -200% 0;
    }
  }

  /* ── 冻结列样式 ──────────────────────────────── */
  .st-th--frozen,
  .st-td--frozen {
    background: var(--st-bg-freeze, #fafbff);
    box-shadow: var(--st-freeze-shadow, 4px 0 8px rgba(31, 35, 41, 0.12));
  }

  .st-th--frozen {
    background: var(--st-col-header-bg, #f5f6f7);
  }

  /* ==================== Empty State ==================== */
  .st-empty-state {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .st-empty-state-inner {
    text-align: center;
    padding: 48px;
    max-width: 640px;
  }
  .st-empty-icon-wrap {
    position: relative;
    margin-bottom: 32px;
  }
  .st-empty-halo {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 160px;
    height: 160px;
    margin: 0 auto;
    border-radius: 50%;
    background: radial-gradient(circle, var(--st-indigo-light) 0%, transparent 70%);
    filter: blur(20px);
  }
  .st-empty-icon-box {
    position: relative;
    width: 80px;
    height: 80px;
    margin: 0 auto;
    border-radius: 18px;
    background: var(--st-indigo-light);
    border: 1px solid var(--st-indigo-border);
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: var(--st-shadow-sm);
  }
  .st-empty-icon {
    font-size: 28px;
    color: var(--st-indigo);
    opacity: 0.7;
  }
  .st-empty-badges {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 8px;
    margin-bottom: 16px;
  }
  .st-empty-badge {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    border: 1px solid;
    padding: 3px 12px;
    font-size: 11px;
    font-weight: 600;
  }
  .st-empty-badge--indigo {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }
  .st-empty-badge--sky {
    border-color: rgba(56, 189, 248, 0.3);
    background: rgba(56, 189, 248, 0.08);
    color: #0284c7;
  }
  .dark .st-empty-badge--sky { color: #7dd3fc; }
  .st-empty-badge--emerald {
    border-color: rgba(52, 211, 153, 0.3);
    background: rgba(52, 211, 153, 0.08);
    color: #059669;
  }
  .dark .st-empty-badge--emerald { color: #6ee7b7; }
  .st-empty-title {
    font-size: 20px;
    font-weight: 600;
    margin: 0 0 8px;
    color: var(--st-text-primary);
    letter-spacing: -0.01em;
  }
  .st-empty-desc {
    font-size: 13px;
    color: var(--st-text-muted);
    margin: 0 0 24px;
    line-height: 1.6;
  }
  .st-empty-feature-grid {
    display: grid;
    gap: 12px;
    grid-template-columns: repeat(3, 1fr);
    margin-bottom: 24px;
    text-align: left;
  }
  @media (max-width: 600px) {
    .st-empty-feature-grid { grid-template-columns: 1fr; }
  }
  .st-empty-feature-card {
    border-radius: 16px;
    border: 1px solid var(--st-border-light);
    background: var(--st-bg-elevated);
    padding: 14px 16px;
  }
  .st-empty-feature-head {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }
  .st-empty-feature-icon {
    display: flex;
    width: 24px;
    height: 24px;
    align-items: center;
    justify-content: center;
    border-radius: 7px;
    flex-shrink: 0;
  }
  .st-empty-feature-icon--emerald { background: rgba(52, 211, 153, 0.12); }
  .st-empty-feature-icon--sky     { background: rgba(56, 189, 248, 0.12); }
  .st-empty-feature-icon--amber   { background: rgba(251, 191, 36, 0.12); }
  .st-empty-feature-icon-inner {
    font-size: 10px;
    color: var(--st-text-secondary);
  }
  .st-empty-feature-label {
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-primary);
  }
  .st-empty-feature-desc {
    font-size: 12px;
    color: var(--st-text-muted);
    line-height: 1.5;
    margin: 0;
  }
  .st-empty-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 12px;
  }
  .st-empty-btn-primary {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 10px 20px;
    font-size: 13px;
    font-weight: 500;
    color: var(--st-text-on-brand);
    background: var(--st-brand-gradient);
    border-radius: 12px;
    box-shadow: var(--st-shadow-sm);
    transition: box-shadow 0.2s;
    cursor: pointer;
  }
  .st-empty-btn-primary:hover { box-shadow: var(--st-shadow-md); }
  .st-empty-btn-secondary {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 10px 16px;
    font-size: 12px;
    font-weight: 500;
    color: var(--st-indigo);
    background: var(--st-indigo-light);
    border: 1px solid var(--st-indigo-border);
    border-radius: 12px;
    transition: background 0.15s, border-color 0.15s;
    cursor: pointer;
  }
  .st-empty-btn-secondary:hover {
    background: var(--st-indigo-light);
    border-color: var(--st-indigo);
  }
  .st-empty-btn-hint {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 10px 16px;
    font-size: 12px;
    font-weight: 500;
    color: var(--st-text-muted);
    background: var(--st-bg-elevated);
    border: 1px solid var(--st-border-light);
    border-radius: 12px;
  }
</style>
