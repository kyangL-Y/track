<template>
  <section class="basehub-card">
    <div class="basehub-section-header">
      <div>
        <strong>视图配置</strong>
        <p>
          保存当前视图的字段显示、筛选、排序，以及 Grid / Kanban / Calendar / Form / Gallery / Chart
          / Dashboard 专属配置。
        </p>
      </div>
      <span>{{ views.length }}</span>
    </div>

    <div class="view-tab-row">
      <button
        v-for="view in views"
        :key="view.id"
        type="button"
        class="view-pill"
        :class="{ 'is-active': activeView?.id === view.id }"
        :disabled="saving"
        @click="$emit('select-view', view.id)"
      >
        {{ view.name }}
      </button>
    </div>

    <form class="view-create-form" @submit.prevent="handleCreateView">
      <input
        v-model.trim="createForm.name"
        class="basehub-input"
        type="text"
        placeholder="新视图名称"
        :disabled="!canEdit"
      />
      <select v-model="createForm.viewType" class="basehub-select" :disabled="!canEdit">
        <option value="grid">Grid</option>
        <option value="kanban">Kanban</option>
        <option value="calendar">Calendar</option>
        <option value="form">Form</option>
        <option value="gallery">Gallery</option>
        <option value="chart">Chart</option>
        <option value="dashboard">Dashboard</option>
      </select>
      <button class="basehub-secondary" type="submit" :disabled="!canEdit || saving">
        添加视图
      </button>
    </form>

    <form v-if="activeView" class="view-config-form" @submit.prevent="handleSaveConfig">
      <div class="view-config-grid">
        <label>
          <span class="field-label">视图名称</span>
          <input
            v-model.trim="configForm.name"
            class="basehub-input"
            type="text"
            :disabled="!canEdit"
          />
        </label>
        <label>
          <span class="field-label">布局密度</span>
          <select v-model="configForm.layout" class="basehub-select" :disabled="!canEdit">
            <option value="compact">Compact</option>
            <option value="comfortable">Comfortable</option>
            <option value="spacious">Spacious</option>
          </select>
        </label>
      </div>

      <div class="config-block">
        <div class="config-block-header">
          <span class="field-label">显示字段</span>
          <span class="field-caption">{{ configForm.visibleFieldIds.length }} 个字段</span>
        </div>
        <div class="checkbox-grid">
          <label v-for="field in fields" :key="field.id" class="checkbox-item">
            <input
              :checked="configForm.visibleFieldIds.includes(field.id)"
              type="checkbox"
              :disabled="!canEdit"
              @change="toggleField(field.id)"
            />
            <span>{{ field.name }}</span>
          </label>
        </div>
      </div>

      <div class="view-config-grid">
        <label>
          <span class="field-label">冻结首列</span>
          <select v-model="configForm.frozenFieldId" class="basehub-select" :disabled="!canEdit">
            <option value="">不冻结</option>
            <option v-for="field in visibleFields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <label class="checkbox-item loose">
          <input v-model="configForm.showFieldDescription" type="checkbox" :disabled="!canEdit" />
          <span>表头显示字段元信息</span>
        </label>
      </div>

      <div class="view-config-grid">
        <label v-if="isKanbanView">
          <span class="field-label">Kanban 泳道字段</span>
          <select v-model="configForm.kanbanFieldId" class="basehub-select" :disabled="!canEdit">
            <option value="">未选择</option>
            <option v-for="field in kanbanFields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <label v-else-if="isCalendarView">
          <span class="field-label">Calendar 日期字段</span>
          <select v-model="configForm.calendarFieldId" class="basehub-select" :disabled="!canEdit">
            <option value="">未选择</option>
            <option v-for="field in calendarFields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <label v-else-if="isGalleryView">
          <span class="field-label">Gallery 标题字段</span>
          <select
            v-model="configForm.galleryTitleFieldId"
            class="basehub-select"
            :disabled="!canEdit"
          >
            <option value="">默认主字段</option>
            <option v-for="field in fields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <label v-else-if="isChartView">
          <span class="field-label">图表分组维度</span>
          <select
            v-model="configForm.chartDimensionFieldId"
            class="basehub-select"
            :disabled="!canEdit"
          >
            <option value="">默认主字段</option>
            <option v-for="field in fields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <label v-else-if="isDashboardView">
          <span class="field-label">仪表盘分组维度</span>
          <select
            v-model="configForm.dashboardDimensionFieldId"
            class="basehub-select"
            :disabled="!canEdit"
          >
            <option value="">默认主字段</option>
            <option v-for="field in fields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <label v-else-if="isFormView">
          <span class="field-label">表单标题</span>
          <input
            v-model.trim="configForm.formTitle"
            class="basehub-input"
            type="text"
            placeholder="例如：项目需求收集"
            :disabled="!canEdit"
          />
        </label>
        <label v-else>
          <span class="field-label">分组字段</span>
          <select v-model="configForm.groupFieldId" class="basehub-select" :disabled="!canEdit">
            <option value="">不分组</option>
            <option v-for="field in fields" :key="field.id" :value="String(field.id)">
              {{ field.name }}
            </option>
          </select>
        </label>
        <div class="view-summary">
          <span class="field-label">当前规则</span>
          <div class="summary-chip-row">
            <span class="summary-chip">筛选 {{ configForm.filters.length }}</span>
            <span class="summary-chip">排序 {{ configForm.sorts.length }}</span>
            <span class="summary-chip">
              {{
                isKanbanView
                  ? configForm.kanbanFieldId
                    ? 'Kanban 已配置'
                    : 'Kanban 未配置'
                  : isCalendarView
                    ? configForm.calendarFieldId
                      ? 'Calendar 已配置'
                      : 'Calendar 未配置'
                    : isGalleryView
                      ? configForm.galleryTitleFieldId
                        ? 'Gallery 已配置'
                        : 'Gallery 默认配置'
                      : isChartView
                        ? configForm.chartDimensionFieldId
                          ? 'Chart 已配置'
                          : 'Chart 默认配置'
                        : isDashboardView
                          ? configForm.dashboardDimensionFieldId
                            ? 'Dashboard 已配置'
                            : 'Dashboard 默认配置'
                          : isFormView
                            ? configForm.formFieldIds.length
                              ? 'Form 已配置'
                              : 'Form 未配置'
                            : configForm.groupFieldId
                              ? '已分组'
                              : '未分组'
              }}
            </span>
          </div>
        </div>
      </div>

      <div v-if="isKanbanView" class="config-empty">
        <span v-if="kanbanFields.length">
          Kanban 本轮仅支持单选字段作为泳道字段，拖拽后会直接更新该字段值。
        </span>
        <span v-else>当前表还没有单选字段，暂时无法配置 Kanban 泳道。</span>
      </div>
      <div v-else-if="isCalendarView" class="config-empty">
        <span v-if="calendarFields.length">
          Calendar 会按所选日期字段把记录映射为月视图事件，没有日期值的记录会留在未排期列表。
        </span>
        <span v-else>当前表还没有日期字段，暂时无法配置 Calendar 视图。</span>
      </div>
      <div v-else-if="isGalleryView" class="config-block">
        <div class="view-config-grid">
          <label>
            <span class="field-label">副标题字段</span>
            <select
              v-model="configForm.gallerySubtitleFieldId"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="">不显示副标题</option>
              <option
                v-for="field in fields"
                :key="`gallery-subtitle-${field.id}`"
                :value="String(field.id)"
              >
                {{ field.name }}
              </option>
            </select>
          </label>
          <label>
            <span class="field-label">封面字段</span>
            <select
              v-model="configForm.galleryCoverFieldId"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="">不显示封面</option>
              <option
                v-for="field in galleryCoverFields"
                :key="`gallery-cover-${field.id}`"
                :value="String(field.id)"
              >
                {{ field.name }}
              </option>
            </select>
          </label>
        </div>
      </div>
      <div v-else-if="isChartView" class="config-block">
        <div class="view-config-grid">
          <label>
            <span class="field-label">图表类型</span>
            <select v-model="configForm.chartType" class="basehub-select" :disabled="!canEdit">
              <option value="bar">柱状图</option>
              <option value="line">折线图</option>
              <option value="pie">饼图</option>
              <option value="doughnut">环形图</option>
            </select>
          </label>
          <label>
            <span class="field-label">统计方式</span>
            <select
              v-model="configForm.chartAggregation"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="count">记录计数</option>
              <option value="sum">求和</option>
              <option value="avg">平均值</option>
              <option value="max">最大值</option>
              <option value="min">最小值</option>
            </select>
          </label>
          <label>
            <span class="field-label">指标字段</span>
            <select
              v-model="configForm.chartMetricFieldId"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="">无（仅计数）</option>
              <option
                v-for="field in chartMetricFields"
                :key="`chart-metric-${field.id}`"
                :value="String(field.id)"
              >
                {{ field.name }}
              </option>
            </select>
          </label>
        </div>
      </div>
      <div v-else-if="isDashboardView" class="config-block">
        <div class="view-config-grid">
          <label>
            <span class="field-label">图表类型</span>
            <select
              v-model="configForm.dashboardChartType"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="bar">柱状图</option>
              <option value="line">折线图</option>
              <option value="pie">饼图</option>
              <option value="doughnut">环形图</option>
            </select>
          </label>
          <label>
            <span class="field-label">统计方式</span>
            <select
              v-model="configForm.dashboardAggregation"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="count">记录计数</option>
              <option value="sum">求和</option>
              <option value="avg">平均值</option>
              <option value="max">最大值</option>
              <option value="min">最小值</option>
            </select>
          </label>
          <label>
            <span class="field-label">指标字段</span>
            <select
              v-model="configForm.dashboardMetricFieldId"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="">无（仅计数）</option>
              <option
                v-for="field in chartMetricFields"
                :key="`dashboard-metric-${field.id}`"
                :value="String(field.id)"
              >
                {{ field.name }}
              </option>
            </select>
          </label>
        </div>
      </div>
      <div v-else-if="isFormView" class="config-block">
        <div class="config-block-header">
          <span class="field-label">表单字段</span>
          <span class="field-caption">{{ configForm.formFieldIds.length }} 个字段</span>
        </div>
        <div class="checkbox-grid">
          <label v-for="field in formFields" :key="`form-${field.id}`" class="checkbox-item">
            <input
              :checked="configForm.formFieldIds.includes(field.id)"
              type="checkbox"
              :disabled="!canEdit"
              @change="toggleFormField(field.id)"
            />
            <span>{{ field.name }}</span>
          </label>
        </div>
        <div class="view-config-grid">
          <label>
            <span class="field-label">表单说明</span>
            <textarea
              v-model.trim="configForm.formDescription"
              class="basehub-input basehub-textarea"
              rows="3"
              placeholder="告诉协作者需要填写什么信息"
              :disabled="!canEdit"
            ></textarea>
          </label>
          <label>
            <span class="field-label">提交按钮文案</span>
            <input
              v-model.trim="configForm.formSubmitLabel"
              class="basehub-input"
              type="text"
              placeholder="提交记录"
              :disabled="!canEdit"
            />
          </label>
        </div>
      </div>

      <div class="config-block">
        <div class="config-block-header">
          <span class="field-label">筛选规则</span>
          <button class="mini-action" type="button" :disabled="!canEdit" @click="addFilter">
            添加筛选
          </button>
        </div>
        <div v-if="configForm.filters.length" class="rule-list">
          <div
            v-for="(filter, index) in configForm.filters"
            :key="`filter-${index}`"
            class="rule-row"
          >
            <select
              v-model="filter.fieldId"
              class="basehub-select"
              :disabled="!canEdit"
              @change="handleFilterFieldChange(filter)"
            >
              <option value="">选择字段</option>
              <option v-for="field in fields" :key="field.id" :value="String(field.id)">
                {{ field.name }}
              </option>
            </select>
            <select
              v-model="filter.operator"
              class="basehub-select"
              :disabled="!canEdit"
              @change="handleFilterOperatorChange(filter)"
            >
              <option value="contains">包含</option>
              <option value="equals">等于</option>
              <option value="not_equals">不等于</option>
              <option value="empty">为空</option>
              <option value="not_empty">不为空</option>
            </select>
            <select
              v-if="!isFilterValueHidden(filter) && isCheckboxFilter(filter)"
              v-model="filter.value"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="">选择状态</option>
              <option
                v-for="option in getCheckboxFilterOptions(filter)"
                :key="option.value"
                :value="option.value"
              >
                {{ option.label }}
              </option>
            </select>
            <select
              v-else-if="!isFilterValueHidden(filter) && isOptionFilter(filter)"
              v-model="filter.value"
              class="basehub-select"
              :disabled="!canEdit"
            >
              <option value="">选择值</option>
              <option
                v-for="option in getFilterSelectOptions(filter)"
                :key="option.value"
                :value="String(option.value)"
              >
                {{ option.label }}
              </option>
            </select>
            <select
              v-else-if="!isFilterValueHidden(filter) && isRelationFilter(filter)"
              v-model="filter.value"
              class="basehub-select"
              :title="getRelationFilterEmptyHint(filter)"
              :disabled="!canEdit"
            >
              <option value="">选择关联记录</option>
              <option v-if="!getFilterRelationOptions(filter).length" value="" disabled>
                暂无可选关联记录，请先在目标表创建记录
              </option>
              <option
                v-for="option in getFilterRelationOptions(filter)"
                :key="option.recordId"
                :value="String(option.recordId)"
              >
                {{ option.label }}
              </option>
            </select>
            <input
              v-else-if="!isFilterValueHidden(filter)"
              v-model.trim="filter.value"
              class="basehub-input"
              :type="resolveFilterInputType(filter)"
              placeholder="筛选值"
              :disabled="!canEdit"
            />
            <button
              class="mini-action danger"
              type="button"
              :disabled="!canEdit"
              @click="removeFilter(index)"
            >
              删除
            </button>
          </div>
        </div>
        <div v-else class="config-empty">还没有筛选规则。</div>
      </div>

      <div class="config-block">
        <div class="config-block-header">
          <span class="field-label">排序规则</span>
          <button class="mini-action" type="button" :disabled="!canEdit" @click="addSort">
            添加排序
          </button>
        </div>
        <div v-if="configForm.sorts.length" class="rule-list">
          <div v-for="(sort, index) in configForm.sorts" :key="`sort-${index}`" class="rule-row">
            <select v-model="sort.fieldId" class="basehub-select" :disabled="!canEdit">
              <option value="">选择字段</option>
              <option v-for="field in fields" :key="field.id" :value="String(field.id)">
                {{ field.name }}
              </option>
            </select>
            <select v-model="sort.direction" class="basehub-select" :disabled="!canEdit">
              <option value="asc">升序</option>
              <option value="desc">降序</option>
            </select>
            <button
              class="mini-action danger"
              type="button"
              :disabled="!canEdit"
              @click="removeSort(index)"
            >
              删除
            </button>
          </div>
        </div>
        <div v-else class="config-empty">还没有排序规则。</div>
      </div>

      <button class="basehub-primary" type="submit" :disabled="!canEdit || saving">
        {{ saving ? '保存中...' : '保存视图配置' }}
      </button>
    </form>
  </section>
</template>

<script setup>
  import { computed, reactive, watch } from 'vue'
  import {
    getFieldConfig,
    isCalendarFieldSupported,
    isKanbanFieldSupported,
    parseConfigJson,
  } from '@/views/basehub/utils'
  import { isEditableField } from '@/views/basehub/fieldMeta'

  const props = defineProps({
    views: {
      type: Array,
      default: () => [],
    },
    activeView: {
      type: Object,
      default: null,
    },
    fields: {
      type: Array,
      default: () => [],
    },
    relationOptionsMap: {
      type: Object,
      default: () => ({}),
    },
    saving: {
      type: Boolean,
      default: false,
    },
    canEdit: {
      type: Boolean,
      default: true,
    },
  })

  const emit = defineEmits(['select-view', 'create-view', 'save-view'])

  const createForm = reactive({
    name: '',
    viewType: 'grid',
  })

  const configForm = reactive({
    name: '',
    layout: 'comfortable',
    visibleFieldIds: [],
    frozenFieldId: '',
    showFieldDescription: false,
    groupFieldId: '',
    kanbanFieldId: '',
    calendarFieldId: '',
    galleryTitleFieldId: '',
    gallerySubtitleFieldId: '',
    galleryCoverFieldId: '',
    chartType: 'bar',
    chartDimensionFieldId: '',
    chartMetricFieldId: '',
    chartAggregation: 'count',
    dashboardChartType: 'bar',
    dashboardDimensionFieldId: '',
    dashboardMetricFieldId: '',
    dashboardAggregation: 'count',
    formFieldIds: [],
    formTitle: '',
    formDescription: '',
    formSubmitLabel: '提交记录',
    filters: [],
    sorts: [],
  })

  const visibleFields = computed(() =>
    props.fields.filter(field => configForm.visibleFieldIds.includes(field.id))
  )
  const kanbanFields = computed(() => props.fields.filter(field => isKanbanFieldSupported(field)))
  const calendarFields = computed(() =>
    props.fields.filter(field => isCalendarFieldSupported(field))
  )
  const galleryCoverFields = computed(() =>
    props.fields.filter(field => field.fieldType === 'attachment')
  )
  const chartMetricFields = computed(() =>
    props.fields.filter(field => field.fieldType === 'number')
  )
  const formFields = computed(() => props.fields.filter(field => isEditableField(field)))
  const isKanbanView = computed(() => props.activeView?.viewType === 'kanban')
  const isCalendarView = computed(() => props.activeView?.viewType === 'calendar')
  const isGalleryView = computed(() => props.activeView?.viewType === 'gallery')
  const isChartView = computed(() => props.activeView?.viewType === 'chart')
  const isDashboardView = computed(() => props.activeView?.viewType === 'dashboard')
  const isFormView = computed(() => props.activeView?.viewType === 'form')

  function findFieldById(fieldId) {
    const normalizedId = Number(fieldId)
    return props.fields.find(field => Number(field.id) === normalizedId) || null
  }

  function resolveFilterFieldType(filter) {
    return String(findFieldById(filter?.fieldId)?.fieldType || '')
  }

  function isFilterValueHidden(filter) {
    return ['empty', 'not_empty'].includes(String(filter?.operator || ''))
  }

  function isCheckboxFilter(filter) {
    return resolveFilterFieldType(filter) === 'checkbox'
  }

  function isOptionFilter(filter) {
    const fieldType = resolveFilterFieldType(filter)
    return fieldType === 'select' || fieldType === 'multi_select'
  }

  function isRelationFilter(filter) {
    return resolveFilterFieldType(filter) === 'relation'
  }

  function resolveFilterInputType(filter) {
    const fieldType = resolveFilterFieldType(filter)
    if (fieldType === 'number') return 'number'
    if (fieldType === 'date') return 'date'
    return 'text'
  }

  function getFilterSelectOptions(filter) {
    const field = findFieldById(filter?.fieldId)
    return getFieldConfig(field).select?.options || []
  }

  function getFilterRelationOptions(filter) {
    const field = findFieldById(filter?.fieldId)
    if (!field) return []
    return props.relationOptionsMap[field.id] || []
  }

  function getRelationFilterEmptyHint(filter) {
    return getFilterRelationOptions(filter).length
      ? ''
      : '目标表暂无可选记录，请先创建关联记录后再筛选。'
  }

  function getCheckboxFilterOptions(filter) {
    const field = findFieldById(filter?.fieldId)
    const config = getFieldConfig(field)
    return [
      { value: 'true', label: config.checkbox?.checkedLabel || '已勾选' },
      { value: 'false', label: config.checkbox?.uncheckedLabel || '未勾选' },
    ]
  }

  function resolveDefaultFilterOperator(filter) {
    return isRelationFilter(filter) ? 'equals' : 'contains'
  }

  function handleFilterFieldChange(filter) {
    filter.operator = resolveDefaultFilterOperator(filter)
    filter.value = ''
  }

  function handleFilterOperatorChange(filter) {
    if (isFilterValueHidden(filter)) {
      filter.value = ''
    }
  }

  watch(
    () => props.activeView,
    view => {
      const config = parseConfigJson(view?.configJson)
      configForm.name = view?.name || ''
      configForm.layout = config.layout || 'comfortable'
      configForm.visibleFieldIds = Array.isArray(config.visibleFieldIds)
        ? config.visibleFieldIds.map(item => Number(item))
        : props.fields.map(field => field.id)
      configForm.frozenFieldId = config.frozenFieldId ? String(config.frozenFieldId) : ''
      configForm.showFieldDescription = Boolean(config.showFieldDescription)
      configForm.groupFieldId = config.groupFieldId ? String(config.groupFieldId) : ''
      configForm.kanbanFieldId = config.kanbanFieldId ? String(config.kanbanFieldId) : ''
      configForm.calendarFieldId = config.calendarFieldId ? String(config.calendarFieldId) : ''
      configForm.galleryTitleFieldId = config.galleryTitleFieldId
        ? String(config.galleryTitleFieldId)
        : ''
      configForm.gallerySubtitleFieldId = config.gallerySubtitleFieldId
        ? String(config.gallerySubtitleFieldId)
        : ''
      configForm.galleryCoverFieldId = config.galleryCoverFieldId
        ? String(config.galleryCoverFieldId)
        : ''
      configForm.chartType = ['bar', 'line', 'pie', 'doughnut'].includes(config.chartType)
        ? config.chartType
        : 'bar'
      configForm.chartDimensionFieldId = config.chartDimensionFieldId
        ? String(config.chartDimensionFieldId)
        : ''
      configForm.chartMetricFieldId = config.chartMetricFieldId
        ? String(config.chartMetricFieldId)
        : ''
      configForm.chartAggregation = ['count', 'sum', 'avg', 'max', 'min'].includes(
        config.chartAggregation
      )
        ? config.chartAggregation
        : 'count'
      configForm.dashboardChartType = ['bar', 'line', 'pie', 'doughnut'].includes(
        config.dashboardChartType
      )
        ? config.dashboardChartType
        : 'bar'
      configForm.dashboardDimensionFieldId = config.dashboardDimensionFieldId
        ? String(config.dashboardDimensionFieldId)
        : ''
      configForm.dashboardMetricFieldId = config.dashboardMetricFieldId
        ? String(config.dashboardMetricFieldId)
        : ''
      configForm.dashboardAggregation = ['count', 'sum', 'avg', 'max', 'min'].includes(
        config.dashboardAggregation
      )
        ? config.dashboardAggregation
        : 'count'
      configForm.formFieldIds = Array.isArray(config.formFieldIds)
        ? config.formFieldIds
            .map(item => Number(item))
            .filter(fieldId => formFields.value.some(field => Number(field.id) === fieldId))
        : formFields.value.map(field => field.id)
      configForm.formTitle = config.formTitle || ''
      configForm.formDescription = config.formDescription || ''
      configForm.formSubmitLabel = config.formSubmitLabel || '提交记录'
      configForm.filters = Array.isArray(config.filters)
        ? config.filters.map(filter => ({
            fieldId: filter?.fieldId ? String(filter.fieldId) : '',
            operator: filter?.operator || 'contains',
            value: filter?.value || '',
          }))
        : []
      configForm.sorts = Array.isArray(config.sorts)
        ? config.sorts.map(sort => ({
            fieldId: sort?.fieldId ? String(sort.fieldId) : '',
            direction: sort?.direction === 'desc' ? 'desc' : 'asc',
          }))
        : []
    },
    { immediate: true }
  )

  function toggleField(fieldId) {
    if (!props.canEdit) return
    if (configForm.visibleFieldIds.includes(fieldId)) {
      configForm.visibleFieldIds = configForm.visibleFieldIds.filter(item => item !== fieldId)
    } else {
      configForm.visibleFieldIds = [...configForm.visibleFieldIds, fieldId]
    }
  }

  function toggleFormField(fieldId) {
    if (!props.canEdit) return
    if (configForm.formFieldIds.includes(fieldId)) {
      configForm.formFieldIds = configForm.formFieldIds.filter(item => item !== fieldId)
    } else {
      configForm.formFieldIds = [...configForm.formFieldIds, fieldId]
    }
  }

  function handleCreateView() {
    if (!props.canEdit) return
    const defaultKanbanFieldId = kanbanFields.value[0]?.id || null
    const defaultCalendarFieldId = calendarFields.value[0]?.id || null
    const defaultMetricFieldId = chartMetricFields.value[0]?.id || null
    const defaultDimensionFieldId = props.fields[0]?.id || null
    const defaultGalleryTitleFieldId = props.fields[0]?.id || null
    const defaultGallerySubtitleFieldId = props.fields[1]?.id || null
    const defaultGalleryCoverFieldId = galleryCoverFields.value[0]?.id || null
    const defaultFormFieldIds = formFields.value.map(field => field.id)
    emit('create-view', {
      name: createForm.name || undefined,
      viewType: createForm.viewType,
      configJson: JSON.stringify({
        layout: 'comfortable',
        visibleFieldIds: props.fields.map(field => field.id),
        frozenFieldId: props.fields[0]?.id || null,
        showFieldDescription: false,
        groupFieldId: null,
        kanbanFieldId: createForm.viewType === 'kanban' ? defaultKanbanFieldId : null,
        calendarFieldId: createForm.viewType === 'calendar' ? defaultCalendarFieldId : null,
        galleryTitleFieldId: createForm.viewType === 'gallery' ? defaultGalleryTitleFieldId : null,
        gallerySubtitleFieldId:
          createForm.viewType === 'gallery' ? defaultGallerySubtitleFieldId : null,
        galleryCoverFieldId: createForm.viewType === 'gallery' ? defaultGalleryCoverFieldId : null,
        chartType: createForm.viewType === 'chart' ? 'bar' : '',
        chartDimensionFieldId: createForm.viewType === 'chart' ? defaultDimensionFieldId : null,
        chartMetricFieldId: createForm.viewType === 'chart' ? defaultMetricFieldId : null,
        chartAggregation:
          createForm.viewType === 'chart' ? (defaultMetricFieldId ? 'sum' : 'count') : '',
        dashboardChartType: createForm.viewType === 'dashboard' ? 'bar' : '',
        dashboardDimensionFieldId:
          createForm.viewType === 'dashboard' ? defaultDimensionFieldId : null,
        dashboardMetricFieldId: createForm.viewType === 'dashboard' ? defaultMetricFieldId : null,
        dashboardAggregation:
          createForm.viewType === 'dashboard' ? (defaultMetricFieldId ? 'sum' : 'count') : '',
        formFieldIds: createForm.viewType === 'form' ? defaultFormFieldIds : [],
        formTitle: createForm.viewType === 'form' ? `${createForm.name || 'Form'} 收集表` : '',
        formDescription: createForm.viewType === 'form' ? '填写下列字段后即可提交一条新记录。' : '',
        formSubmitLabel: createForm.viewType === 'form' ? '提交记录' : '',
        filters: [],
        sorts: [],
      }),
    })
    createForm.name = ''
    createForm.viewType = 'grid'
  }

  function handleSaveConfig() {
    if (!props.canEdit) return
    const normalizedChartType = ['bar', 'line', 'pie', 'doughnut'].includes(configForm.chartType)
      ? configForm.chartType
      : 'bar'
    const normalizedDashboardChartType = ['bar', 'line', 'pie', 'doughnut'].includes(
      configForm.dashboardChartType
    )
      ? configForm.dashboardChartType
      : 'bar'
    const normalizedChartAggregation = ['count', 'sum', 'avg', 'max', 'min'].includes(
      configForm.chartAggregation
    )
      ? configForm.chartAggregation
      : 'count'
    const normalizedDashboardAggregation = ['count', 'sum', 'avg', 'max', 'min'].includes(
      configForm.dashboardAggregation
    )
      ? configForm.dashboardAggregation
      : 'count'
    emit('save-view', {
      name: configForm.name || props.activeView?.name,
      viewType: props.activeView?.viewType || 'grid',
      configJson: JSON.stringify({
        layout: configForm.layout,
        visibleFieldIds: configForm.visibleFieldIds,
        frozenFieldId: configForm.frozenFieldId ? Number(configForm.frozenFieldId) : null,
        showFieldDescription: configForm.showFieldDescription,
        groupFieldId:
          props.activeView?.viewType === 'grid' && configForm.groupFieldId
            ? Number(configForm.groupFieldId)
            : null,
        kanbanFieldId:
          isKanbanView.value && configForm.kanbanFieldId ? Number(configForm.kanbanFieldId) : null,
        calendarFieldId:
          isCalendarView.value && configForm.calendarFieldId
            ? Number(configForm.calendarFieldId)
            : null,
        galleryTitleFieldId:
          isGalleryView.value && configForm.galleryTitleFieldId
            ? Number(configForm.galleryTitleFieldId)
            : null,
        gallerySubtitleFieldId:
          isGalleryView.value && configForm.gallerySubtitleFieldId
            ? Number(configForm.gallerySubtitleFieldId)
            : null,
        galleryCoverFieldId:
          isGalleryView.value && configForm.galleryCoverFieldId
            ? Number(configForm.galleryCoverFieldId)
            : null,
        chartType: isChartView.value ? normalizedChartType : '',
        chartDimensionFieldId:
          isChartView.value && configForm.chartDimensionFieldId
            ? Number(configForm.chartDimensionFieldId)
            : null,
        chartMetricFieldId:
          isChartView.value && configForm.chartMetricFieldId
            ? Number(configForm.chartMetricFieldId)
            : null,
        chartAggregation: isChartView.value ? normalizedChartAggregation : '',
        dashboardChartType: isDashboardView.value ? normalizedDashboardChartType : '',
        dashboardDimensionFieldId:
          isDashboardView.value && configForm.dashboardDimensionFieldId
            ? Number(configForm.dashboardDimensionFieldId)
            : null,
        dashboardMetricFieldId:
          isDashboardView.value && configForm.dashboardMetricFieldId
            ? Number(configForm.dashboardMetricFieldId)
            : null,
        dashboardAggregation: isDashboardView.value ? normalizedDashboardAggregation : '',
        formFieldIds: isFormView.value ? configForm.formFieldIds : [],
        formTitle: isFormView.value ? configForm.formTitle : '',
        formDescription: isFormView.value ? configForm.formDescription : '',
        formSubmitLabel: isFormView.value ? configForm.formSubmitLabel || '提交记录' : '',
        filters: configForm.filters
          .filter(filter => filter.fieldId && filter.operator)
          .map(filter => ({
            fieldId: Number(filter.fieldId),
            operator: filter.operator,
            value: filter.value || '',
          })),
        sorts: configForm.sorts
          .filter(sort => sort.fieldId)
          .map(sort => ({
            fieldId: Number(sort.fieldId),
            direction: sort.direction,
          })),
        fieldSummaries: props.fields.map(field => ({
          fieldId: field.id,
          type: field.fieldType,
          config: getFieldConfig(field),
        })),
      }),
    })
  }

  function addFilter() {
    if (!props.canEdit) return
    configForm.filters.push({
      fieldId: '',
      operator: 'contains',
      value: '',
    })
  }

  function removeFilter(index) {
    if (!props.canEdit) return
    configForm.filters.splice(index, 1)
  }

  function addSort() {
    if (!props.canEdit) return
    configForm.sorts.push({
      fieldId: '',
      direction: 'asc',
    })
  }

  function removeSort(index) {
    if (!props.canEdit) return
    configForm.sorts.splice(index, 1)
  }
</script>

<style scoped>
  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
    padding: 16px;
  }

  .basehub-section-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
  }

  .basehub-section-header strong {
    color: #0f172a;
    font-size: 14px;
  }

  .basehub-section-header p {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .basehub-section-header span {
    color: #64748b;
    font-size: 12px;
  }

  .view-tab-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
  }

  .view-pill {
    border: 1px solid rgba(148, 163, 184, 0.24);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.9);
    color: #334155;
    cursor: pointer;
    padding: 8px 12px;
  }

  .view-pill.is-active {
    border-color: rgba(37, 99, 235, 0.28);
    background: #dbeafe;
    color: #1d4ed8;
    font-weight: 600;
  }

  .view-create-form,
  .view-config-form {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .view-create-form {
    margin-bottom: 12px;
  }

  .view-config-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .view-config-grid label {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .field-label {
    color: #334155;
    font-size: 12px;
    font-weight: 600;
  }

  .field-caption {
    color: #64748b;
    font-size: 12px;
  }

  .view-summary,
  .config-block {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .summary-chip-row,
  .config-block-header {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .summary-chip {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    background: rgba(37, 99, 235, 0.1);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    padding: 4px 8px;
  }

  .rule-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .rule-row {
    display: grid;
    grid-template-columns: minmax(0, 1.1fr) minmax(0, 0.9fr) minmax(0, 1fr) auto;
    gap: 8px;
    align-items: center;
  }

  .config-empty {
    border: 1px dashed rgba(148, 163, 184, 0.5);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.7);
    color: #64748b;
    font-size: 12px;
    padding: 12px;
  }

  .mini-action {
    border: none;
    border-radius: 10px;
    background: rgba(226, 232, 240, 0.9);
    color: #0f172a;
    cursor: pointer;
    font: inherit;
    font-size: 12px;
    font-weight: 600;
    padding: 8px 10px;
  }

  .mini-action.danger {
    background: rgba(254, 226, 226, 0.9);
    color: #b91c1c;
  }

  .checkbox-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
  }

  .checkbox-item {
    display: flex;
    align-items: center;
    gap: 8px;
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 14px;
    background: #fff;
    padding: 10px 12px;
  }

  .checkbox-item.loose {
    margin-top: 24px;
  }

  .basehub-input,
  .basehub-select {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .basehub-textarea {
    min-height: 96px;
    resize: vertical;
  }

  .basehub-primary,
  .basehub-secondary {
    border: none;
    border-radius: 14px;
    cursor: pointer;
    font: inherit;
    font-weight: 600;
    padding: 10px 14px;
  }

  .basehub-primary {
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
  }

  .basehub-secondary {
    background: #e2e8f0;
    color: #0f172a;
  }

  .view-pill:disabled,
  .basehub-input:disabled,
  .basehub-select:disabled,
  .basehub-primary:disabled,
  .basehub-secondary:disabled,
  .checkbox-item input:disabled,
  .mini-action:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  @media (max-width: 760px) {
    .view-config-grid,
    .checkbox-grid,
    .rule-row {
      grid-template-columns: 1fr;
    }
  }
</style>
