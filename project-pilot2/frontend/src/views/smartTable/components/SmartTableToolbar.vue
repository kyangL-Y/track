<template>
  <div class="st-toolbar">
    <div v-if="selectedRows.length > 0" class="st-batch-bar">
      <div class="st-batch-copy">
        <span class="st-batch-kicker">Batch</span>
        <strong class="st-batch-title">已选 {{ selectedRows.length }} 条记录</strong>
        <span class="st-batch-desc">批量操作保持在顶部，不再让底部状态栏重复抢注意力。</span>
      </div>
      <div class="st-batch-actions">
        <button
          type="button"
          class="st-toolbar-btn st-toolbar-btn--soft"
          @click="$emit('show-ai-insight-panel')"
        >
          <i class="fas fa-magic"></i>
          <span>AI 洞察</span>
        </button>
        <button
          type="button"
          class="st-toolbar-btn st-toolbar-btn--soft"
          @click="$emit('show-automation-panel')"
        >
          <i class="fas fa-bolt"></i>
          <span>自动化</span>
        </button>
        <button
          v-if="canManage && hasAiFields"
          type="button"
          class="st-toolbar-btn st-toolbar-btn--soft"
          :disabled="aiAutofilling"
          @click="$emit('batch-ai-autofill')"
        >
          <i class="fas fa-magic"></i>
          <span>{{ aiAutofilling ? 'AI 填充中' : 'AI 填充' }}</span>
        </button>
        <button type="button" class="st-toolbar-btn" @click="$emit('clear-selection')">
          <span>取消选择</span>
        </button>
        <button
          v-if="canManage"
          type="button"
          class="st-toolbar-btn st-toolbar-btn--danger"
          @click="$emit('batch-delete')"
        >
          <i class="fas fa-trash-alt"></i>
          <span>批量删除</span>
        </button>
      </div>
    </div>

    <div v-else class="st-toolbar-row">
      <div class="st-toolbar-left">
        <div class="st-search-wrap">
          <svg class="st-search-icon" viewBox="0 0 14 14" fill="none">
            <circle cx="6" cy="6" r="4.5" stroke="currentColor" stroke-width="1.3" />
            <path
              d="M9.5 9.5L13 13"
              stroke="currentColor"
              stroke-width="1.3"
              stroke-linecap="round"
            />
          </svg>
          <label for="smart-table-search-input" class="sr-only">搜索记录</label>
          <input
            id="smart-table-search-input"
            :value="searchKeyword"
            type="text"
            placeholder="搜索记录、字段或内容"
            class="st-search-input"
            @input="$emit('update:search-keyword', $event.target.value)"
          />
        </div>

        <div class="st-toolbar-state">
          <span class="st-toolbar-chip st-toolbar-chip--primary">{{ rowHeightLabel }}</span>
          <span v-if="activeFilterCount" class="st-toolbar-chip st-toolbar-chip--filter">
            {{ activeFilterCount }} 个筛选
          </span>
          <span v-if="activeSortCount" class="st-toolbar-chip st-toolbar-chip--sort">
            {{ activeSortCount }} 个排序
          </span>
          <span v-if="groupByField" class="st-toolbar-chip st-toolbar-chip--group">已分组</span>
        </div>

        <button
          type="button"
          class="st-toolbar-btn st-toolbar-btn--soft"
          @click="viewSettingsVisible = true"
        >
          <i class="fas fa-sliders-h"></i>
          <span>视图设置</span>
        </button>
      </div>

      <div v-if="showInlineWorkspaceActions" class="st-toolbar-center">
        <button type="button" class="st-toolbar-mini-btn" @click="triggerToolbarAction('filter')">
          <i class="fas fa-filter"></i>
          <span>筛选</span>
          <span v-if="activeFilterCount" class="st-toolbar-mini-badge">
            {{ activeFilterCount }}
          </span>
        </button>
        <button type="button" class="st-toolbar-mini-btn" @click="triggerToolbarAction('sort')">
          <i class="fas fa-sort-amount-down"></i>
          <span>排序</span>
          <span v-if="activeSortCount" class="st-toolbar-mini-badge">{{ activeSortCount }}</span>
        </button>
        <button
          type="button"
          class="st-toolbar-mini-btn"
          :class="{ 'st-toolbar-mini-btn--active': !!groupByField }"
          @click="triggerToolbarAction('group')"
        >
          <i class="fas fa-layer-group"></i>
          <span>分组</span>
          <span v-if="groupByField" class="st-toolbar-mini-badge st-toolbar-mini-badge--dot">
            ON
          </span>
        </button>
        <button
          v-if="canManage"
          type="button"
          class="st-toolbar-mini-btn"
          :class="{ 'st-toolbar-mini-btn--active': fieldManagerActive }"
          @click="triggerToolbarAction('field-manager')"
        >
          <i class="fas fa-columns"></i>
          <span>字段</span>
        </button>
        <button
          type="button"
          class="st-toolbar-mini-btn"
          @click="triggerToolbarAction('automation')"
        >
          <i class="fas fa-bolt"></i>
          <span>自动化</span>
        </button>
      </div>

      <div class="st-toolbar-right">
        <div class="st-toolbar-history">
          <button
            type="button"
            class="st-toolbar-icon-btn"
            :disabled="!canUndo"
            title="撤销 (Ctrl+Z)"
            @click="$emit('undo')"
          >
            <i class="fas fa-undo"></i>
          </button>
          <button
            type="button"
            class="st-toolbar-icon-btn"
            :disabled="!canRedo"
            title="重做 (Ctrl+Shift+Z)"
            @click="$emit('redo')"
          >
            <i class="fas fa-redo"></i>
          </button>
        </div>

        <button
          v-if="canManage"
          type="button"
          class="st-toolbar-btn"
          @click="$emit('open-share-dialog')"
        >
          <i class="fas fa-share-alt"></i>
          <span>共享</span>
        </button>

        <button type="button" class="st-toolbar-btn" @click="$emit('export-data')">
          <i class="fas fa-download"></i>
          <span>导出</span>
        </button>

        <button
          type="button"
          class="st-toolbar-btn st-toolbar-btn--ai"
          @click="$emit('show-ai-insight-panel')"
        >
          <i class="fas fa-sparkles"></i>
          <span>AI</span>
        </button>

        <div class="st-toolbar-dropdown-wrap">
          <button
            type="button"
            class="st-toolbar-btn"
            :class="{ 'st-toolbar-btn--active': showMoreMenu || mobileMoreVisible }"
            @click="toggleMoreMenu"
          >
            <i class="fas fa-ellipsis-h"></i>
            <span>更多</span>
          </button>
        </div>

        <button
          v-if="canManage"
          type="button"
          class="st-toolbar-primary"
          @click="$emit('open-record-dialog')"
        >
          <i class="fas fa-plus"></i>
          <span>新增记录</span>
        </button>
      </div>
    </div>
  </div>

  <Teleport to="body">
    <div
      v-if="showMoreMenu && !isTablet"
      class="st-more-system-backdrop"
      @click.self="closeTransientMenus"
    >
      <aside
        class="st-more-panel st-more-panel--system"
        role="dialog"
        aria-modal="true"
        aria-label="更多功能"
      >
        <div class="st-more-panel-header">
          <div class="st-more-panel-copy">
            <strong class="st-more-panel-title">更多功能</strong>
            <span class="st-more-panel-desc">低频功能集中在这里。</span>
          </div>
          <button type="button" class="st-more-panel-close" @click="closeTransientMenus">
            <i class="fas fa-times"></i>
          </button>
        </div>

        <div class="st-more-panel-sections">
          <section v-for="group in desktopMoreGroups" :key="group.key" class="st-more-section">
            <div class="st-more-section-head">
              <div>
                <strong class="st-more-section-title">{{ group.title }}</strong>
                <p class="st-more-section-desc">{{ group.description }}</p>
              </div>
            </div>
            <div class="st-more-action-grid">
              <button
                v-for="item in group.items"
                :key="item.id"
                type="button"
                class="st-more-action-card"
                @click="runMoreAction(item.id)"
              >
                <span class="st-more-action-icon">
                  <i :class="item.icon"></i>
                </span>
                <span class="st-more-action-copy">
                  <strong>{{ item.label }}</strong>
                  <small>{{ item.description }}</small>
                </span>
                <span v-if="item.badge" class="st-more-action-badge">{{ item.badge }}</span>
              </button>
            </div>
          </section>

          <section class="st-more-section st-more-section--fields">
            <div class="st-more-section-head st-more-section-head--inline">
              <div>
                <strong class="st-more-section-title">字段可见性</strong>
                <p class="st-more-section-desc">{{ fieldVisibilitySummary }}</p>
              </div>
              <button
                type="button"
                class="st-more-panel-toggle"
                @click="fieldVisibilityExpanded = !fieldVisibilityExpanded"
              >
                {{ fieldVisibilityExpanded ? '收起' : '展开' }}
              </button>
            </div>

            <div v-if="fieldVisibilityExpanded" class="st-field-visibility-list">
              <div v-if="allFields.length === 0" class="st-panel-empty">当前没有可管理的字段。</div>
              <button
                v-for="field in allFields"
                :key="field.fieldKey"
                type="button"
                class="st-field-visibility-item"
                @click="toggleFieldVisibility(field.fieldKey)"
              >
                <span class="st-field-visibility-copy">
                  <strong>{{ field.name }}</strong>
                  <small>{{ isFieldHidden(field.fieldKey) ? '已隐藏' : '显示中' }}</small>
                </span>
                <span
                  class="st-field-visibility-switch"
                  :class="{ 'is-on': !isFieldHidden(field.fieldKey) }"
                >
                  <span class="st-field-visibility-switch-knob"></span>
                </span>
              </button>
            </div>
          </section>
        </div>
      </aside>
    </div>
  </Teleport>

  <Teleport to="body">
    <div
      v-if="isTablet && mobileMoreVisible"
      class="st-toolbar-sheet-backdrop"
      @click.self="setMobileMoreVisible(false)"
    >
      <div
        id="smart-table-mobile-more-sheet"
        class="st-toolbar-sheet"
        role="dialog"
        aria-modal="true"
        aria-label="更多操作"
        @click.stop
      >
        <div class="st-toolbar-sheet-handle" aria-hidden="true"></div>
        <div class="st-toolbar-sheet-header">
          <h3 class="st-toolbar-sheet-title">更多操作</h3>
          <button
            type="button"
            class="st-toolbar-sheet-close"
            aria-label="关闭"
            @click="setMobileMoreVisible(false)"
          >
            <i class="fas fa-times"></i>
          </button>
        </div>
        <div class="st-toolbar-sheet-body">
          <div class="st-more-panel st-more-panel--mobile">
            <div class="st-more-panel-header st-more-panel-header--mobile">
              <div class="st-more-panel-copy">
                <strong class="st-more-panel-title">更多功能</strong>
                <span class="st-more-panel-desc">低频功能集中在这里。</span>
              </div>
            </div>

            <div class="st-more-panel-sections">
              <section v-for="group in mobileMoreGroups" :key="group.key" class="st-more-section">
                <div class="st-more-section-head">
                  <div>
                    <strong class="st-more-section-title">{{ group.title }}</strong>
                    <p class="st-more-section-desc">{{ group.description }}</p>
                  </div>
                </div>
                <div class="st-more-action-grid st-more-action-grid--mobile">
                  <button
                    v-for="item in group.items"
                    :key="item.id"
                    type="button"
                    class="st-more-action-card st-more-action-card--mobile"
                    @click="runMoreAction(item.id)"
                  >
                    <span class="st-more-action-icon">
                      <i :class="item.icon"></i>
                    </span>
                    <span class="st-more-action-copy">
                      <strong>{{ item.label }}</strong>
                      <small>{{ item.description }}</small>
                    </span>
                    <span v-if="item.badge" class="st-more-action-badge">{{ item.badge }}</span>
                  </button>
                </div>
              </section>

              <section class="st-more-section st-more-section--fields">
                <div class="st-more-section-head st-more-section-head--inline">
                  <div>
                    <strong class="st-more-section-title">字段可见性</strong>
                    <p class="st-more-section-desc">{{ fieldVisibilitySummary }}</p>
                  </div>
                </div>

                <div class="st-field-visibility-list st-field-visibility-list--mobile">
                  <div v-if="allFields.length === 0" class="st-panel-empty">
                    当前没有可管理的字段。
                  </div>
                  <button
                    v-for="field in allFields"
                    :key="field.fieldKey"
                    type="button"
                    class="st-field-visibility-item"
                    @click="toggleFieldVisibility(field.fieldKey)"
                  >
                    <span class="st-field-visibility-copy">
                      <strong>{{ field.name }}</strong>
                      <small>{{ isFieldHidden(field.fieldKey) ? '已隐藏' : '显示中' }}</small>
                    </span>
                    <span
                      class="st-field-visibility-switch"
                      :class="{ 'is-on': !isFieldHidden(field.fieldKey) }"
                    >
                      <span class="st-field-visibility-switch-knob"></span>
                    </span>
                  </button>
                </div>
              </section>
            </div>
          </div>
        </div>
      </div>
    </div>
  </Teleport>

  <SmartTableViewSettingsPanel
    :visible="viewSettingsVisible"
    :can-manage="canManage"
    :active-filter-count="activeFilterCount"
    :active-sort-count="activeSortCount"
    :group-by-field="groupByField"
    :cond-format-active="condFormatActive"
    :field-manager-active="fieldManagerActive"
    :row-height="rowHeight"
    @close="closeViewSettingsPanel"
    @open-filter="$emit('show-filter-panel')"
    @open-sort="$emit('show-sort-panel')"
    @open-group="$emit('toggle-group-panel')"
    @open-cond-format="$emit('toggle-cond-format-panel')"
    @open-fields="$emit('toggle-field-manager')"
    @set-row-height="handleViewSettingsRowHeight"
  />
</template>

<script setup lang="ts">
  import { computed, onMounted, onUnmounted, ref } from 'vue'
  import SmartTableViewSettingsPanel from './SmartTableViewSettingsPanel.vue'

  interface Props {
    searchKeyword?: string
    canManage?: boolean
    isViewer?: boolean
    activeFilters?: any[]
    activeSorts?: any[]
    groupByField?: string | null
    rowHeight?: 'compact' | 'standard' | 'comfortable'
    canUndo?: boolean
    canRedo?: boolean
    hasAiFields?: boolean
    aiAutofilling?: boolean
    fieldManagerActive?: boolean
    condFormatActive?: boolean
    mobileMoreVisible?: boolean
    selectedRows?: any[]
    allFields?: any[]
    hiddenFields?: string[]
  }

  interface Emits {
    (e: 'update:search-keyword', value: string): void
    (e: 'open-share-dialog'): void
    (e: 'show-filter-panel'): void
    (e: 'show-sort-panel'): void
    (e: 'toggle-group-panel'): void
    (e: 'set-row-height', height: string): void
    (e: 'toggle-field-manager'): void
    (e: 'open-collection-form'): void
    (e: 'export-data'): void
    (e: 'toggle-cond-format-panel'): void
    (e: 'undo'): void
    (e: 'redo'): void
    (e: 'show-automation-panel'): void
    (e: 'show-data-sync-panel'): void
    (e: 'show-ai-insight-panel'): void
    (e: 'batch-ai-autofill'): void
    (e: 'open-record-dialog'): void
    (e: 'update:mobile-more-visible', value: boolean): void
    (e: 'batch-delete'): void
    (e: 'clear-selection'): void
    (e: 'toggle-field-visibility', fieldKey: string): void
  }

  interface MoreActionItem {
    id: string
    label: string
    description: string
    icon: string
    badge?: string | null
  }

  interface MoreActionGroup {
    key: string
    title: string
    description: string
    items: MoreActionItem[]
  }

  const props = withDefaults(defineProps<Props>(), {
    searchKeyword: '',
    canManage: false,
    isViewer: false,
    activeFilters: () => [],
    activeSorts: () => [],
    groupByField: null,
    rowHeight: 'standard',
    canUndo: false,
    canRedo: false,
    hasAiFields: false,
    aiAutofilling: false,
    fieldManagerActive: false,
    condFormatActive: false,
    mobileMoreVisible: false,
    selectedRows: () => [],
    allFields: () => [],
    hiddenFields: () => [],
  })

  const emit = defineEmits<Emits>()

  const showMoreMenu = ref(false)
  const fieldVisibilityExpanded = ref(false)
  const viewportWidth = ref(typeof window === 'undefined' ? 1440 : window.innerWidth)
  const viewSettingsVisible = ref(false)

  const isTablet = computed(() => viewportWidth.value <= 1024)
  const showInlineWorkspaceActions = computed(() => viewportWidth.value >= 1500)
  const mobileMoreVisible = computed(() => props.mobileMoreVisible)
  const activeFilterCount = computed(() => props.activeFilters.length)
  const activeSortCount = computed(() => props.activeSorts.length)
  const hiddenFieldCount = computed(() => props.hiddenFields.length)
  const visibleFieldCount = computed(() =>
    Math.max(props.allFields.length - hiddenFieldCount.value, 0)
  )
  const fieldVisibilitySummary = computed(() => {
    if (props.allFields.length === 0) return '当前没有可管理的字段。'
    if (hiddenFieldCount.value === 0) return `当前显示全部 ${props.allFields.length} 个字段`
    return `当前显示 ${visibleFieldCount.value} / ${props.allFields.length} 个字段`
  })
  const rowHeightLabel = computed(() => {
    if (props.rowHeight === 'compact') return '紧凑'
    if (props.rowHeight === 'comfortable') return '宽松'
    return '标准'
  })
  const desktopMoreGroups = computed<MoreActionGroup[]>(() => {
    const groups: MoreActionGroup[] = []

    if (!showInlineWorkspaceActions.value) {
      const quickItems: MoreActionItem[] = [
        {
          id: 'filter',
          label: '筛选',
          description: activeFilterCount.value
            ? `当前 ${activeFilterCount.value} 条筛选`
            : '按条件过滤记录',
          icon: 'fas fa-filter',
          badge: activeFilterCount.value ? String(activeFilterCount.value) : null,
        },
        {
          id: 'sort',
          label: '排序',
          description: activeSortCount.value
            ? `当前 ${activeSortCount.value} 条排序`
            : '设置排序优先级',
          icon: 'fas fa-sort-amount-down',
          badge: activeSortCount.value ? String(activeSortCount.value) : null,
        },
        {
          id: 'group',
          label: '分组',
          description: props.groupByField
            ? `按 ${props.groupByField} 分组`
            : '将记录按字段聚合展示',
          icon: 'fas fa-layer-group',
          badge: props.groupByField ? 'ON' : null,
        },
      ]
      if (props.canManage) {
        quickItems.push({
          id: 'field-manager',
          label: '字段',
          description: '管理字段顺序和可见性',
          icon: 'fas fa-columns',
          badge: props.fieldManagerActive ? '已展开' : null,
        })
      }
      quickItems.push({
        id: 'automation',
        label: '自动化',
        description: '配置流程触发规则',
        icon: 'fas fa-bolt',
      })

      groups.push({
        key: 'quick-actions',
        title: '常用操作',
        description: '工具栏折叠后可在这里继续操作。',
        items: quickItems,
      })
    }

    const extensionItems: MoreActionItem[] = [
      {
        id: 'data-sync',
        label: '数据汇总',
        description: '勾选业务来源并自动同步到表格',
        icon: 'fas fa-database',
      },
      {
        id: 'collection-form',
        label: '收集表',
        description: '把当前字段对外发布为收集入口',
        icon: 'fas fa-clipboard-list',
      },
    ]
    if (showInlineWorkspaceActions.value) {
      extensionItems.splice(1, 0, {
        id: 'automation',
        label: '自动化',
        description: '配置触发规则和动作链',
        icon: 'fas fa-bolt',
      })
    }

    groups.push(
      {
        key: 'layout',
        title: '布局与视图',
        description: '调整当前视图展示。',
        items: [
          {
            id: 'cond-format',
            label: '条件格式',
            description: '让重点状态在表里更容易被扫到',
            icon: 'fas fa-palette',
            badge: props.condFormatActive ? '已启用' : null,
          },
        ],
      },
      {
        key: 'extensions',
        title: '流程与扩展',
        description: '扩展能力入口。',
        items: extensionItems,
      }
    )

    return groups
  })
  const mobileMoreGroups = computed<MoreActionGroup[]>(() => [
    {
      key: 'collab',
      title: '协作与出口',
      description: '共享、导出和洞察。',
      items: [
        {
          id: 'share',
          label: '共享',
          description: '邀请成员或复制访问方式',
          icon: 'fas fa-share-alt',
        },
        {
          id: 'export',
          label: '导出',
          description: '导出当前视图数据',
          icon: 'fas fa-download',
        },
        {
          id: 'ai-insight',
          label: 'AI 洞察',
          description: '快速查看 AI 提示和分析入口',
          icon: 'fas fa-sparkles',
        },
      ],
    },
    ...desktopMoreGroups.value,
  ])

  function isFieldHidden(fieldKey: string) {
    return props.hiddenFields.includes(fieldKey)
  }

  function toggleFieldVisibility(fieldKey: string) {
    emit('toggle-field-visibility', fieldKey)
  }

  function closeDropdowns() {
    showMoreMenu.value = false
  }

  function closeTransientMenus() {
    setMobileMoreVisible(false)
    closeDropdowns()
    fieldVisibilityExpanded.value = false
  }

  function closeViewSettingsPanel() {
    viewSettingsVisible.value = false
  }

  function setMobileMoreVisible(visible: boolean) {
    emit('update:mobile-more-visible', visible)
  }

  function handleViewSettingsRowHeight(height: string) {
    emit('set-row-height', height)
    closeViewSettingsPanel()
  }

  function openViewSettings() {
    viewSettingsVisible.value = true
    closeTransientMenus()
  }

  function toggleMoreMenu() {
    if (isTablet.value) {
      closeDropdowns()
      setMobileMoreVisible(true)
      return
    }
    const next = !showMoreMenu.value
    closeDropdowns()
    showMoreMenu.value = next
    if (!next) {
      fieldVisibilityExpanded.value = false
    }
  }

  function triggerToolbarAction(actionId: string) {
    switch (actionId) {
      case 'filter':
        emit('show-filter-panel')
        break
      case 'sort':
        emit('show-sort-panel')
        break
      case 'group':
        emit('toggle-group-panel')
        break
      case 'field-manager':
      case 'automation':
      case 'view-settings':
      case 'cond-format':
      case 'data-sync':
      case 'collection-form':
      case 'share':
      case 'export':
      case 'ai-insight':
        runMoreAction(actionId)
        return
      default:
        break
    }
    closeTransientMenus()
  }

  function runMoreAction(actionId: string) {
    switch (actionId) {
      case 'filter':
        emit('show-filter-panel')
        closeTransientMenus()
        break
      case 'sort':
        emit('show-sort-panel')
        closeTransientMenus()
        break
      case 'group':
        emit('toggle-group-panel')
        closeTransientMenus()
        break
      case 'view-settings':
        openViewSettings()
        break
      case 'field-manager':
        emit('toggle-field-manager')
        closeTransientMenus()
        break
      case 'cond-format':
        emit('toggle-cond-format-panel')
        closeTransientMenus()
        break
      case 'collection-form':
        emit('open-collection-form')
        closeTransientMenus()
        break
      case 'data-sync':
        emit('show-data-sync-panel')
        closeTransientMenus()
        break
      case 'automation':
        emit('show-automation-panel')
        closeTransientMenus()
        break
      case 'share':
        emit('open-share-dialog')
        closeTransientMenus()
        break
      case 'export':
        emit('export-data')
        closeTransientMenus()
        break
      case 'ai-insight':
        emit('show-ai-insight-panel')
        closeTransientMenus()
        break
      default:
        break
    }
  }

  function handleResize() {
    viewportWidth.value = window.innerWidth
    if (!isTablet.value) {
      setMobileMoreVisible(false)
    }
  }

  function handleDocumentClick(event: any) {
    const target = event.target as any
    if (!target) return

    if (
      showMoreMenu.value &&
      !target.closest('.st-toolbar-dropdown-wrap') &&
      !target.closest('.st-more-panel--system')
    ) {
      closeTransientMenus()
    }
  }

  onMounted(() => {
    if (typeof window === 'undefined') return
    window.addEventListener('resize', handleResize)
    document.addEventListener('click', handleDocumentClick)
  })

  onUnmounted(() => {
    if (typeof window === 'undefined') return
    window.removeEventListener('resize', handleResize)
    document.removeEventListener('click', handleDocumentClick)
  })
</script>

<style scoped>
  .st-toolbar {
    position: relative;
    z-index: var(--st-z-toolbar);
    display: flex;
    align-items: center;
    min-height: 54px;
    padding: 8px 14px;
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
    backdrop-filter: blur(10px);
  }

  .st-toolbar-row,
  .st-batch-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;
    gap: 12px;
  }

  .st-toolbar-left,
  .st-toolbar-center,
  .st-toolbar-right,
  .st-batch-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .st-toolbar-left,
  .st-toolbar-right {
    min-width: 0;
  }

  .st-toolbar-center {
    flex: 1;
    min-width: 0;
    justify-content: center;
    overflow-x: auto;
    padding: 0 6px;
    scrollbar-width: none;
  }

  .st-toolbar-center::-webkit-scrollbar {
    display: none;
  }

  .st-search-wrap {
    position: relative;
    display: flex;
    align-items: center;
  }

  .st-search-icon {
    position: absolute;
    left: 12px;
    width: 14px;
    height: 14px;
    color: var(--st-text-muted);
    pointer-events: none;
  }

  .st-search-input {
    width: 280px;
    height: 34px;
    padding: 0 14px 0 36px;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    font-size: 13px;
    outline: none;
    transition:
      width 0.18s ease,
      border-color 0.18s ease,
      background-color 0.18s ease,
      box-shadow 0.18s ease;
  }

  .st-search-input:focus {
    width: 320px;
    background: var(--st-bg-surface);
    border-color: var(--st-border-focus);
    box-shadow: 0 0 0 3px rgba(20, 86, 240, 0.08);
  }

  .st-search-input::placeholder {
    color: var(--st-text-disabled);
  }

  .st-toolbar-state {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
    flex-wrap: wrap;
  }

  .st-toolbar-chip {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-toolbar-chip--primary {
    color: var(--st-text-primary);
  }

  .st-toolbar-chip--filter {
    border-color: var(--st-teal-border);
    background: var(--st-teal-light);
    color: var(--st-teal);
  }

  .st-toolbar-chip--sort {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-toolbar-chip--group {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
    color: var(--st-indigo);
  }

  .st-toolbar-mini-btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 30px;
    padding: 0 10px;
    border: 1px solid var(--st-border);
    border-radius: 999px;
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    white-space: nowrap;
    transition:
      border-color 0.18s ease,
      background-color 0.18s ease,
      color 0.18s ease;
  }

  .st-toolbar-mini-btn:hover {
    background: var(--st-bg-hover);
    border-color: var(--st-border-strong);
    color: var(--st-text-primary);
  }

  .st-toolbar-mini-btn--active {
    border-color: var(--st-border-brand);
    background: var(--st-bg-active);
    color: var(--st-brand);
  }

  .st-toolbar-mini-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 18px;
    height: 18px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-toolbar-mini-badge--dot {
    letter-spacing: 0.02em;
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-toolbar-btn,
  .st-toolbar-primary,
  .st-toolbar-icon-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 32px;
    padding: 0 12px;
    border: 1px solid transparent;
    border-radius: 10px;
    background: transparent;
    color: var(--st-text-secondary);
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    white-space: nowrap;
    transition:
      background-color 0.18s ease,
      border-color 0.18s ease,
      color 0.18s ease,
      box-shadow 0.18s ease;
  }

  .st-toolbar-btn:hover,
  .st-toolbar-icon-btn:hover:not(:disabled) {
    background: var(--st-bg-hover);
    border-color: var(--st-border);
    color: var(--st-text-primary);
  }

  .st-toolbar-btn--active {
    border-color: var(--st-border-brand);
    background: var(--st-bg-active);
    color: var(--st-brand);
  }

  .st-toolbar-btn--soft {
    border-color: var(--st-border);
    background: var(--st-bg-surface);
  }

  .st-toolbar-btn--danger {
    border-color: var(--st-error-light);
    background: var(--st-danger-light);
    color: var(--st-error);
  }

  .st-toolbar-btn--danger:hover {
    border-color: var(--st-border-error);
    background: var(--st-error-light);
    color: var(--st-error);
  }

  .st-toolbar-btn--ai {
    border-color: var(--st-brand-light);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-toolbar-primary {
    border-color: var(--st-brand-light);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .st-toolbar-primary:hover {
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .st-toolbar-history {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding-right: 2px;
  }

  .st-toolbar-icon-btn {
    width: 32px;
    padding: 0;
  }

  .st-toolbar-icon-btn:disabled {
    opacity: 0.35;
    cursor: not-allowed;
  }

  .st-toolbar-dropdown-wrap {
    position: relative;
  }

  .st-more-panel {
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    box-shadow: 0 8px 18px rgba(15, 23, 42, 0.08);
  }

  .st-more-panel--desktop {
    position: absolute;
    top: calc(100% + 8px);
    right: 0;
    z-index: var(--st-z-dropdown);
    width: 360px;
    border-radius: 12px;
    overflow: hidden;
  }

  .st-more-system-backdrop {
    position: fixed;
    inset: 0;
    z-index: 325;
    display: flex;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(2px);
  }

  .st-more-panel--system {
    width: clamp(360px, 30vw, 460px);
    height: 100dvh;
    border-left: 1px solid var(--st-border);
    border-radius: 0;
    box-shadow: -14px 0 28px rgba(15, 23, 42, 0.16);
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .st-more-panel--system .st-more-panel-header {
    padding: 14px;
    border-bottom-color: var(--st-border);
  }

  .st-more-panel--system .st-more-panel-sections {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    padding: 14px;
  }

  .st-more-panel--mobile {
    border: none;
    box-shadow: none;
    background: transparent;
  }

  .st-more-panel-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    padding: 12px;
    border-bottom: 1px solid var(--st-border);
  }

  .st-more-panel-header--mobile {
    padding: 0 2px 14px;
  }

  .st-more-panel-copy {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
  }

  .st-more-panel-kicker {
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-more-panel-title {
    color: var(--st-text-primary);
    font-size: 14px;
    font-weight: 700;
  }

  .st-more-panel-desc {
    color: var(--st-text-muted);
    font-size: 11px;
    line-height: 1.4;
  }

  .st-more-panel-close {
    width: 30px;
    height: 30px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-surface);
    color: var(--st-text-muted);
    cursor: pointer;
  }

  .st-more-panel-close:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .st-more-panel-sections {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 12px;
  }

  .st-more-section {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .st-more-section-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .st-more-section-head--inline {
    align-items: center;
  }

  .st-more-section-title {
    display: block;
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 700;
  }

  .st-more-section-desc {
    margin: 4px 0 0;
    color: var(--st-text-muted);
    font-size: 12px;
    line-height: 1.45;
  }

  .st-more-panel-toggle {
    min-height: 28px;
    padding: 0 10px;
    border: 1px solid var(--st-border);
    border-radius: 999px;
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
  }

  .st-more-panel-toggle:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .st-more-action-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .st-more-action-grid--mobile {
    grid-template-columns: 1fr;
  }

  .st-more-action-card {
    display: flex;
    align-items: flex-start;
    gap: 12px;
    min-height: 64px;
    padding: 10px;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-surface);
    cursor: pointer;
    text-align: left;
    transition: border-color 0.18s ease;
  }

  .st-more-action-card:hover {
    border-color: var(--st-border-brand);
  }

  .st-more-action-card--mobile {
    min-height: 60px;
  }

  .st-more-action-icon {
    width: 30px;
    height: 30px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    flex-shrink: 0;
  }

  .st-more-action-copy {
    display: flex;
    flex: 1;
    min-width: 0;
    flex-direction: column;
    gap: 4px;
  }

  .st-more-action-copy strong {
    color: var(--st-text-primary);
    font-size: 12px;
    font-weight: 700;
  }

  .st-more-action-copy small {
    color: var(--st-text-muted);
    font-size: 11px;
    line-height: 1.35;
  }

  .st-more-action-badge {
    display: inline-flex;
    align-items: center;
    align-self: flex-start;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-batch-bar {
    min-height: 40px;
    padding: 2px 0;
  }

  .st-batch-copy {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
  }

  .st-batch-kicker {
    display: inline-flex;
    align-items: center;
    min-height: 24px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-batch-title {
    font-size: 14px;
    color: var(--st-text-primary);
  }

  .st-batch-desc {
    font-size: 12px;
    color: var(--st-text-muted);
  }

  .st-panel-empty {
    padding: 10px 12px;
    color: var(--st-text-muted);
    font-size: 12px;
    text-align: center;
    border: 1px dashed var(--st-border);
    border-radius: 12px;
    background: var(--st-bg-sunken);
  }

  .st-field-visibility-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .st-field-visibility-list--mobile {
    max-height: 320px;
    overflow-y: auto;
    padding-right: 2px;
  }

  .st-field-visibility-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    min-height: 50px;
    padding: 0 12px;
    border: 1px solid var(--st-border);
    border-radius: 14px;
    background: var(--st-bg-surface);
    cursor: pointer;
    text-align: left;
  }

  .st-field-visibility-item:hover {
    border-color: var(--st-border-brand);
    background: var(--st-bg-hover);
  }

  .st-field-visibility-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 2px;
  }

  .st-field-visibility-copy strong {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
  }

  .st-field-visibility-copy small {
    color: var(--st-text-muted);
    font-size: 12px;
  }

  .st-field-visibility-switch {
    position: relative;
    width: 34px;
    height: 20px;
    border-radius: 999px;
    border: none;
    background: var(--st-border-strong);
    cursor: pointer;
    padding: 0;
  }

  .st-field-visibility-switch.is-on {
    background: var(--st-brand);
  }

  .st-field-visibility-switch-knob {
    position: absolute;
    top: 2px;
    left: 2px;
    width: 16px;
    height: 16px;
    border-radius: 999px;
    background: var(--st-bg-surface);
    transition: transform 0.18s ease;
  }

  .st-field-visibility-switch.is-on .st-field-visibility-switch-knob {
    transform: translateX(14px);
  }

  .st-toolbar-sheet-backdrop {
    position: fixed;
    inset: 0;
    z-index: 240;
    display: flex;
    align-items: flex-end;
    justify-content: center;
    padding: 20px 12px 0;
    background: var(--st-bg-overlay);
  }

  .st-toolbar-sheet {
    width: min(100%, 480px);
    max-height: calc(100dvh - 20px);
    border-radius: 22px 22px 0 0;
    background: var(--st-bg-surface);
    box-shadow: 0 20px 40px rgba(15, 23, 42, 0.18);
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .st-toolbar-sheet-handle {
    width: 38px;
    height: 4px;
    border-radius: 999px;
    background: var(--st-border-strong);
    margin: 10px auto 0;
  }

  .st-toolbar-sheet-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 16px 12px;
  }

  .st-toolbar-sheet-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-toolbar-sheet-close {
    width: 32px;
    height: 32px;
    border: none;
    border-radius: 10px;
    background: var(--st-bg-hover);
    color: var(--st-text-muted);
    cursor: pointer;
  }

  .st-toolbar-sheet-body {
    padding: 0 12px 18px;
    overflow-y: auto;
  }

  @media (max-width: 1200px) {
    .st-search-input {
      width: 220px;
    }

    .st-search-input:focus {
      width: 260px;
    }
  }

  @media (max-width: 1024px) {
    .st-toolbar {
      min-height: auto;
      padding: 10px 12px;
    }

    .st-toolbar-row,
    .st-batch-bar {
      flex-wrap: wrap;
      align-items: stretch;
    }

    .st-toolbar-left,
    .st-toolbar-center,
    .st-toolbar-right,
    .st-batch-actions {
      flex-wrap: wrap;
    }

    .st-toolbar-center {
      display: none;
    }

    .st-search-input {
      width: 100%;
      min-width: 220px;
    }

    .st-search-input:focus {
      width: 100%;
    }

    .st-batch-copy {
      flex-wrap: wrap;
    }

    .st-more-panel--desktop {
      width: 340px;
    }

    .st-more-action-grid {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 768px) {
    .st-toolbar {
      padding: 8px 10px;
    }

    .st-toolbar-left,
    .st-toolbar-center,
    .st-toolbar-right {
      width: 100%;
    }

    .st-toolbar-right {
      justify-content: space-between;
    }

    .st-toolbar-state {
      width: 100%;
      order: 3;
    }

    .st-toolbar-btn span,
    .st-toolbar-primary span {
      display: none;
    }

    .st-toolbar-btn,
    .st-toolbar-primary {
      min-width: 34px;
      padding: 0 10px;
    }

    .st-toolbar-history {
      order: -1;
    }

    .st-batch-actions {
      width: 100%;
      justify-content: flex-start;
    }

    .st-batch-desc {
      display: none;
    }
  }
</style>
