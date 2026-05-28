<template>
  <Teleport to="body">
    <transition name="slide-right">
      <div v-if="visible" class="st-ai-panel" @click.self="$emit('close')">
        <div class="st-ai-panel-inner" :class="{ 'st-ai-panel-inner--focus': focusMode }">
          <header class="st-ai-panel-header">
            <div class="st-ai-header-copy">
              <div class="st-ai-header-topline">
                <span class="st-ai-kicker">AI 工作台</span>
                <span class="st-ai-status-pill" :class="`st-ai-status-pill--${analysisState}`">
                  {{ analysisStateLabel }}
                </span>
              </div>
              <div class="st-ai-title-row">
                <div class="st-ai-logo">
                  <svg class="w-4 h-4 text-white" viewBox="0 0 16 16" fill="none">
                    <path
                      d="M8 1a7 7 0 110 14A7 7 0 018 1z"
                      stroke="currentColor"
                      stroke-width="1.3"
                    />
                    <path
                      d="M5.5 8h5M8 5.5v5"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linecap="round"
                    />
                  </svg>
                </div>
                <div>
                  <h3 class="st-ai-title">AI 数据洞察</h3>
                  <p class="st-ai-desc">
                    把当前表格当成一个分析工作区，围绕摘要、异常、建议和问答持续追问。
                  </p>
                </div>
              </div>
              <div class="st-ai-context-pills">
                <span
                  v-for="pill in contextPills"
                  :key="pill.label"
                  class="st-ai-context-pill"
                  :class="`st-ai-context-pill--${pill.tone}`"
                >
                  {{ pill.label }}
                </span>
              </div>
            </div>
            <div class="st-ai-header-actions">
              <button
                v-if="result || analyzing"
                type="button"
                class="st-ai-view-toggle"
                @click="focusMode = !focusMode"
              >
                {{ focusMode ? '完整视图' : '专注视图' }}
              </button>
              <button class="st-ai-close" @click="$emit('close')">
                <svg class="w-4 h-4" viewBox="0 0 16 16" fill="none">
                  <path
                    d="M4 4l8 8M12 4l-8 8"
                    stroke="currentColor"
                    stroke-width="1.5"
                    stroke-linecap="round"
                  />
                </svg>
              </button>
            </div>
          </header>

          <div class="st-ai-body" :class="{ 'st-ai-body--focus': focusMode }">
            <div v-if="!focusMode" class="st-ai-query-card st-ai-query-card--scope">
              <div class="st-ai-query-copy">
                <span class="st-ai-query-label">分析范围</span>
                <p class="st-ai-query-hint">支持只分析某一张表，或同时分析多张表。</p>
              </div>
              <div class="st-ai-scope-head">
                <span class="st-ai-scope-count">{{ selectedTableSummary }}</span>
                <div class="st-ai-scope-actions">
                  <button type="button" class="st-ai-scope-btn" @click="selectCurrentTableOnly">
                    仅当前表
                  </button>
                  <button type="button" class="st-ai-scope-btn" @click="selectAllTables">
                    全选
                  </button>
                </div>
              </div>
              <div class="st-ai-scope-list">
                <label v-for="table in selectableTables" :key="table.id" class="st-ai-scope-item">
                  <input
                    v-model="selectedTableIds"
                    type="checkbox"
                    class="st-ai-scope-checkbox"
                    :value="table.id"
                  />
                  <span class="st-ai-scope-name">{{ table.name }}</span>
                </label>
              </div>
            </div>

            <div class="st-ai-query-card">
              <div class="st-ai-query-copy">
                <span class="st-ai-query-label">提问 AI</span>
                <p class="st-ai-query-hint">
                  例如：本月新增多少、哪些字段异常最多、哪些记录值得继续跟进。
                </p>
                <div v-if="focusMode" class="st-ai-focus-actions">
                  <span class="st-ai-focus-meta">当前范围：{{ selectedTableSummary }}</span>
                  <button type="button" class="st-ai-scope-btn" @click="focusMode = false">
                    修改范围
                  </button>
                </div>
              </div>
              <div class="st-ai-query-input-wrap">
                <svg class="st-ai-query-icon" viewBox="0 0 16 16" fill="none">
                  <circle cx="7" cy="7" r="5" stroke="currentColor" stroke-width="1.3" />
                  <path
                    d="M11 11l3.5 3.5"
                    stroke="currentColor"
                    stroke-width="1.3"
                    stroke-linecap="round"
                  />
                </svg>
                <input
                  v-model="queryInput"
                  type="text"
                  class="st-ai-query-input"
                  placeholder="输入你想验证的问题"
                  @keyup.enter="analyze"
                />
                <button
                  class="st-ai-query-btn"
                  :disabled="analyzing || !selectedTableIds.length"
                  @click="analyze"
                >
                  {{ analyzing ? '分析中...' : '开始分析' }}
                </button>
              </div>
            </div>

            <div v-if="!focusMode" class="st-ai-summary-grid">
              <div v-for="card in summaryCards" :key="card.label" class="st-ai-summary-card">
                <span class="st-ai-summary-label">{{ card.label }}</span>
                <strong class="st-ai-summary-value">{{ card.value }}</strong>
                <span class="st-ai-summary-hint">{{ card.hint }}</span>
              </div>
            </div>

            <div ref="resultsRef" class="st-ai-results">
              <div v-if="analyzing" class="st-ai-loading">
                <div class="st-ai-loading-spinner"></div>
                <strong class="st-ai-loading-title">AI 正在整理数据上下文</strong>
                <p class="st-ai-loading-desc">正在计算统计结果、异常和可执行建议。</p>
              </div>

              <div v-else-if="!result" class="st-ai-empty">
                <div class="st-ai-empty-icon">
                  <svg class="w-8 h-8" viewBox="0 0 24 24" fill="none">
                    <path
                      d="M12 2a10 10 0 1010 10A10 10 0 0012 2z"
                      stroke="currentColor"
                      stroke-width="1.5"
                    />
                    <path
                      d="M8 12h8M12 8v8"
                      stroke="currentColor"
                      stroke-width="1.5"
                      stroke-linecap="round"
                    />
                  </svg>
                </div>
                <strong class="st-ai-empty-title">还没有分析结果</strong>
                <p class="st-ai-empty-desc">
                  点击“开始分析”获取第一轮摘要，也可以直接输入业务问题，让 AI 给出定向回答。
                </p>
              </div>

              <template v-else>
                <section
                  v-for="section in insightSections"
                  :key="section.key"
                  class="st-ai-section"
                  :class="`st-ai-section--${section.tone}`"
                >
                  <div class="st-ai-section-head">
                    <div class="st-ai-section-title-wrap">
                      <span class="st-ai-section-icon">
                        <svg v-if="section.key === 'stats'" viewBox="0 0 16 16" fill="none">
                          <rect
                            x="2"
                            y="2"
                            width="12"
                            height="12"
                            rx="2"
                            stroke="currentColor"
                            stroke-width="1.3"
                          />
                          <path
                            d="M5 10V7M8 10V5M11 10V8"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linecap="round"
                          />
                        </svg>
                        <svg v-else-if="section.key === 'summary'" viewBox="0 0 16 16" fill="none">
                          <rect
                            x="2"
                            y="2"
                            width="12"
                            height="12"
                            rx="2"
                            stroke="currentColor"
                            stroke-width="1.3"
                          />
                          <path
                            d="M5 5h6M5 8h4M5 11h5"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linecap="round"
                          />
                        </svg>
                        <svg v-else-if="section.key === 'insights'" viewBox="0 0 16 16" fill="none">
                          <path
                            d="M8 1v2M8 13v2M1 8h2M13 8h2M3.5 3.5l1.4 1.4M11.1 11.1l1.4 1.4M3.5 12.5l1.4-1.4M11.1 4.9l1.4-1.4"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linecap="round"
                          />
                        </svg>
                        <svg
                          v-else-if="section.key === 'anomalies'"
                          viewBox="0 0 16 16"
                          fill="none"
                        >
                          <path
                            d="M8 1.5L1 14h14L8 1.5z"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linejoin="round"
                          />
                          <path
                            d="M8 6v4M8 12v.5"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linecap="round"
                          />
                        </svg>
                        <svg
                          v-else-if="section.key === 'suggestions'"
                          viewBox="0 0 16 16"
                          fill="none"
                        >
                          <path
                            d="M8 1a7 7 0 110 14A7 7 0 018 1z"
                            stroke="currentColor"
                            stroke-width="1.3"
                          />
                          <path
                            d="M5.5 8l2 2 3-3.5"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linecap="round"
                            stroke-linejoin="round"
                          />
                        </svg>
                        <svg v-else viewBox="0 0 16 16" fill="none">
                          <path
                            d="M2 3h12v8H5l-3 3V3z"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linejoin="round"
                          />
                        </svg>
                      </span>
                      <div>
                        <h4 class="st-ai-section-title">{{ section.title }}</h4>
                        <p class="st-ai-section-desc">{{ section.description }}</p>
                      </div>
                    </div>
                    <span class="st-ai-section-badge">
                      {{ section.badge }}
                    </span>
                  </div>

                  <template v-if="section.key === 'stats'">
                    <div class="st-ai-stat-grid">
                      <div v-for="card in statsCards" :key="card.label" class="st-ai-stat-card">
                        <span class="st-ai-stat-label">{{ card.label }}</span>
                        <strong class="st-ai-stat-value">{{ card.value }}</strong>
                        <span class="st-ai-stat-hint">{{ card.hint }}</span>
                      </div>
                    </div>
                  </template>

                  <template v-else-if="section.key === 'summary' || section.key === 'answer'">
                    <div class="st-ai-rich-copy">{{ section.content }}</div>
                  </template>

                  <template v-else>
                    <ul class="st-ai-list">
                      <li v-for="(item, index) in section.items" :key="`${section.key}-${index}`">
                        <span class="st-ai-list-index">{{ index + 1 }}</span>
                        <span class="st-ai-list-text">{{ item }}</span>
                      </li>
                    </ul>
                  </template>
                </section>
              </template>
            </div>
          </div>
        </div>
      </div>
    </transition>
  </Teleport>
</template>

<script setup>
  import { computed, nextTick, ref, watch } from 'vue'
  import { aiAnalyzeTable } from '@/api/smartTable'

  const props = defineProps({
    visible: Boolean,
    tableId: { type: [Number, String], default: null },
    tables: { type: Array, default: () => [] },
  })

  defineEmits(['close'])

  const queryInput = ref('')
  const analyzing = ref(false)
  const result = ref(null)
  const selectedTableIds = ref([])
  const focusMode = ref(false)
  const resultsRef = ref(null)

  const selectableTables = computed(() =>
    (Array.isArray(props.tables) ? props.tables : [])
      .filter(table => table && table.id != null)
      .map(table => ({
        id: String(table.id),
        name: table.name || `表格 #${table.id}`,
      }))
  )

  const selectedTableSummary = computed(() => {
    const total = selectableTables.value.length
    const selected = selectedTableIds.value.length
    if (!total) return '暂无可分析表格'
    if (!selected) return '未选择表格'
    if (selected === 1) {
      const table = selectableTables.value.find(item => item.id === selectedTableIds.value[0])
      return `当前：${table?.name || '1 张表'}`
    }
    return `已选择 ${selected} / ${total} 张表`
  })

  const selectedTableNames = computed(() =>
    selectableTables.value
      .filter(table => selectedTableIds.value.includes(table.id))
      .map(table => table.name)
  )

  watch(
    [() => props.visible, () => props.tableId, selectableTables],
    ([visible, tableId, tables]) => {
      if (!visible || !tables.length) return
      const currentId = tableId != null ? String(tableId) : null
      if (currentId && tables.some(table => table.id === currentId)) {
        selectedTableIds.value = [currentId]
        return
      }
      if (!selectedTableIds.value.length) {
        selectedTableIds.value = [tables[0].id]
      }
    },
    { immediate: true }
  )

  watch(
    () => props.visible,
    visible => {
      if (!visible) {
        focusMode.value = false
      }
    }
  )

  const numericStats = computed(() => {
    if (!result.value?.stats) return {}
    const out = {}
    for (const [key, val] of Object.entries(result.value.stats)) {
      if (typeof val === 'object' && val !== null && 'avg' in val) {
        out[key] = val
      }
    }
    return out
  })

  const analysisState = computed(() => {
    if (analyzing.value) return 'loading'
    if (result.value?.anomalies?.length) return 'warning'
    if (result.value) return 'ready'
    return 'idle'
  })

  const analysisStateLabel = computed(
    () =>
      ({
        idle: '待分析',
        loading: '分析中',
        ready: '已生成',
        warning: '发现异常',
      })[analysisState.value] || '待分析'
  )

  const summaryCards = computed(() => [
    {
      label: '记录上下文',
      value: result.value?.stats?.totalRecords ? String(result.value.stats.totalRecords) : '--',
      hint: result.value ? '本轮分析涵盖的记录数' : '等待第一次分析',
    },
    {
      label: '关键洞察',
      value: String(result.value?.insights?.length || 0),
      hint: result.value ? '可直接用于决策的发现' : '分析后自动生成',
    },
    {
      label: '异常信号',
      value: String(result.value?.anomalies?.length || 0),
      hint: result.value ? '建议优先复查的风险点' : '等待检测',
    },
  ])

  const contextPills = computed(() => {
    const pills = [{ label: analysisStateLabel.value, tone: analysisState.value }]
    if (selectedTableIds.value.length > 1) {
      pills.push({ label: `${selectedTableIds.value.length} 张表`, tone: 'query' })
    } else if (selectedTableNames.value.length === 1) {
      pills.push({ label: selectedTableNames.value[0], tone: 'query' })
    }
    if (queryInput.value.trim()) {
      pills.push({ label: '定向提问', tone: 'query' })
    }
    if (result.value?.answer) {
      pills.push({ label: '问答已生成', tone: 'answer' })
    }
    return pills
  })

  const statsCards = computed(() => {
    const cards = []
    if (result.value?.stats?.totalRecords != null) {
      cards.push({
        label: '总记录数',
        value: formatNum(result.value.stats.totalRecords),
        hint: 'AI 本轮读取的样本规模',
      })
    }
    Object.entries(numericStats.value).forEach(([name, stats]) => {
      cards.push({
        label: `${name} 平均`,
        value: formatNum(stats.avg),
        hint: `字段 ${name} 的平均值`,
      })
    })
    return cards
  })

  const insightSections = computed(() => {
    const sections = []
    if (statsCards.value.length) {
      sections.push({
        key: 'stats',
        tone: 'stats',
        title: '基础统计',
        description: '先快速确认样本量和数值字段的总体走势。',
        badge: `${statsCards.value.length} 项`,
      })
    }
    if (result.value?.summary) {
      sections.push({
        key: 'summary',
        tone: 'summary',
        title: '数据摘要',
        description: '帮助你先形成一段可读的全局判断。',
        badge: '摘要',
        content: result.value.summary,
      })
    }
    if (result.value?.insights?.length) {
      sections.push({
        key: 'insights',
        tone: 'insight',
        title: '关键洞察',
        description: '适合直接带回工作台继续筛选、分组或行动。',
        badge: `${result.value.insights.length} 条`,
        items: result.value.insights,
      })
    }
    if (result.value?.anomalies?.length) {
      sections.push({
        key: 'anomalies',
        tone: 'warning',
        title: '异常检测',
        description: '需要优先回到表格中复查的数据点。',
        badge: `${result.value.anomalies.length} 条`,
        items: result.value.anomalies,
      })
    }
    if (result.value?.suggestions?.length) {
      sections.push({
        key: 'suggestions',
        tone: 'success',
        title: '优化建议',
        description: '把洞察转成下一步动作，便于直接执行。',
        badge: `${result.value.suggestions.length} 条`,
        items: result.value.suggestions,
      })
    }
    if (result.value?.answer) {
      sections.push({
        key: 'answer',
        tone: 'answer',
        title: 'AI 回答',
        description: '针对当前问题给出的定向说明。',
        badge: '问答',
        content: result.value.answer,
      })
    }
    return sections
  })

  function formatNum(v) {
    if (v == null) return '-'
    return Number.isInteger(v) ? v.toLocaleString() : Number(v).toFixed(2)
  }

  function selectAllTables() {
    selectedTableIds.value = selectableTables.value.map(table => table.id)
  }

  function selectCurrentTableOnly() {
    const currentId = props.tableId != null ? String(props.tableId) : null
    if (currentId && selectableTables.value.some(table => table.id === currentId)) {
      selectedTableIds.value = [currentId]
      return
    }
    if (selectableTables.value.length) {
      selectedTableIds.value = [selectableTables.value[0].id]
    }
  }

  function normalizeAnalyzeResponse(payload) {
    return payload?.data || payload || {}
  }

  function asArray(value) {
    return Array.isArray(value) ? value : []
  }

  function uniqueList(items) {
    return [
      ...new Set(
        asArray(items)
          .map(item => (item == null ? '' : String(item).trim()))
          .filter(Boolean)
      ),
    ]
  }

  function toNumber(value) {
    const num = Number(value)
    return Number.isFinite(num) ? num : 0
  }

  function mergeStats(analysisList) {
    const merged = { totalRecords: 0 }
    const numericStatsMap = {}
    const distributionMap = {}

    analysisList.forEach(item => {
      const stats = item?.data?.stats || {}
      merged.totalRecords += toNumber(stats.totalRecords)

      Object.entries(stats).forEach(([key, value]) => {
        if (key === 'totalRecords') return

        if (
          value &&
          typeof value === 'object' &&
          ('avg' in value || 'sum' in value || 'count' in value)
        ) {
          const count = toNumber(value.count)
          const sum = 'sum' in value ? toNumber(value.sum) : toNumber(value.avg) * count
          const min = 'min' in value ? toNumber(value.min) : null
          const max = 'max' in value ? toNumber(value.max) : null
          const current = numericStatsMap[key] || {
            count: 0,
            sum: 0,
            min: null,
            max: null,
          }
          current.count += count
          current.sum += sum
          current.min =
            current.min == null ? min : min == null ? current.min : Math.min(current.min, min)
          current.max =
            current.max == null ? max : max == null ? current.max : Math.max(current.max, max)
          numericStatsMap[key] = current
          return
        }

        if (key.endsWith('_distribution') && value && typeof value === 'object') {
          const current = distributionMap[key] || {}
          Object.entries(value).forEach(([option, count]) => {
            current[option] = (current[option] || 0) + toNumber(count)
          })
          distributionMap[key] = current
        }
      })
    })

    Object.entries(numericStatsMap).forEach(([key, value]) => {
      merged[key] = {
        count: value.count,
        sum: Number(value.sum.toFixed(4)),
        avg: value.count ? Number((value.sum / value.count).toFixed(4)) : 0,
        min: value.min,
        max: value.max,
      }
    })

    Object.entries(distributionMap).forEach(([key, value]) => {
      merged[key] = value
    })

    return merged
  }

  function mergeAnalysisResult(analysisList, selectedNames, query) {
    const mergedStats = mergeStats(analysisList)
    const insights = uniqueList(analysisList.flatMap(item => asArray(item?.data?.insights))).slice(
      0,
      18
    )
    const anomalies = uniqueList(
      analysisList.flatMap(item => asArray(item?.data?.anomalies))
    ).slice(0, 18)
    const suggestions = uniqueList(
      analysisList.flatMap(item => asArray(item?.data?.suggestions))
    ).slice(0, 18)
    const summaries = uniqueList(analysisList.map(item => item?.data?.summary)).slice(0, 3)
    const totalRecords = toNumber(mergedStats.totalRecords)

    const summaryParts = [`本次共分析 ${analysisList.length} 张表，覆盖 ${totalRecords} 条记录。`]
    if (summaries.length) {
      summaryParts.push(summaries.join(' '))
    }

    let answer = ''
    if (query) {
      answer = analysisList
        .map(item => `【${item.name}】${item?.data?.answer || item?.data?.summary || '暂无回答'}`)
        .join('\n')
    }

    return {
      stats: mergedStats,
      summary: summaryParts.join(' ').trim(),
      insights,
      anomalies,
      suggestions,
      answer,
      tableNames: selectedNames,
    }
  }

  async function analyze() {
    if (analyzing.value || !selectedTableIds.value.length) return
    analyzing.value = true
    try {
      const payload = queryInput.value ? { query: queryInput.value } : null
      const selectedTables = selectableTables.value.filter(table =>
        selectedTableIds.value.includes(table.id)
      )
      const requests = selectedTables.map(async table => {
        const res = await aiAnalyzeTable(table.id, payload)
        return {
          id: table.id,
          name: table.name,
          data: normalizeAnalyzeResponse(res),
        }
      })

      const settled = await Promise.allSettled(requests)
      const successList = settled
        .filter(item => item.status === 'fulfilled')
        .map(item => item.value)
      const failedCount = settled.length - successList.length

      if (!successList.length) {
        throw new Error('all analyze requests failed')
      }

      result.value =
        successList.length === 1
          ? successList[0].data
          : mergeAnalysisResult(
              successList,
              selectedTables.map(table => table.name),
              queryInput.value?.trim()
            )

      if (failedCount > 0) {
        const failedHint = `有 ${failedCount} 张表分析失败，请稍后重试。`
        result.value.suggestions = uniqueList([...(result.value.suggestions || []), failedHint])
      }
      focusMode.value = true
      await nextTick()
      resultsRef.value?.scrollTo?.({ top: 0, behavior: 'smooth' })
    } catch (_error) {
      result.value = {
        summary: '分析失败，请稍后重试。',
        insights: [],
        anomalies: [],
        suggestions: [],
      }
      focusMode.value = true
      await nextTick()
      resultsRef.value?.scrollTo?.({ top: 0, behavior: 'smooth' })
    } finally {
      analyzing.value = false
    }
  }
</script>

<style scoped>
  .st-ai-panel {
    position: fixed;
    inset: 0;
    z-index: 210;
    display: flex;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(8px);
  }

  .st-ai-panel-inner {
    width: min(58vw, 880px);
    height: 100%;
    display: flex;
    flex-direction: column;
    border-left: 1px solid rgba(226, 232, 240, 0.72);
    background:
      radial-gradient(circle at top left, rgba(139, 92, 246, 0.14), transparent 42%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.95));
    box-shadow: -20px 0 48px rgba(15, 23, 42, 0.14);
  }

  .st-ai-panel-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    padding: 22px 22px 18px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
    background:
      radial-gradient(circle at top left, rgba(167, 139, 250, 0.18), transparent 38%),
      linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94));
  }

  .st-ai-header-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 12px;
  }

  .st-ai-header-topline,
  .st-ai-title-row,
  .st-ai-query-input-wrap,
  .st-ai-section-head {
    display: flex;
    align-items: center;
  }

  .st-ai-header-topline,
  .st-ai-section-head {
    justify-content: space-between;
    gap: 12px;
  }

  .st-ai-kicker {
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--st-ai-accent);
  }

  .st-ai-status-pill,
  .st-ai-context-pill,
  .st-ai-section-badge {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 11px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-ai-status-pill--idle {
    color: var(--st-text-secondary);
  }

  .st-ai-status-pill--loading {
    border-color: var(--st-ai-accent-border);
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent);
  }

  .st-ai-status-pill--ready {
    border-color: var(--st-ai-ready-border);
    background: var(--st-ai-ready-bg);
    color: var(--st-ai-ready-text);
  }

  .st-ai-status-pill--warning {
    border-color: var(--st-ai-warning-border);
    background: var(--st-ai-warning-bg);
    color: var(--st-ai-warning-text);
  }

  .st-ai-logo {
    display: inline-flex;
    width: 42px;
    height: 42px;
    flex-shrink: 0;
    align-items: center;
    justify-content: center;
    border-radius: 16px;
    background: var(--st-ai-accent-gradient);
    box-shadow: 0 14px 28px var(--st-ai-accent-shadow);
  }

  .st-ai-title-row {
    align-items: flex-start;
    gap: 12px;
  }

  .st-ai-title {
    font-size: 24px;
    font-weight: 700;
    line-height: 1.1;
    letter-spacing: -0.03em;
    color: var(--st-text-primary);
  }

  .st-ai-desc {
    margin-top: 6px;
    font-size: 13px;
    line-height: 1.65;
    color: var(--st-text-secondary);
  }

  .st-ai-context-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-ai-context-pill--loading,
  .st-ai-context-pill--query {
    border-color: var(--st-ai-accent-border);
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent);
  }

  .st-ai-context-pill--ready,
  .st-ai-context-pill--answer {
    border-color: var(--st-ai-ready-border);
    background: var(--st-ai-ready-bg);
    color: var(--st-ai-ready-text);
  }

  .st-ai-context-pill--warning {
    border-color: var(--st-ai-warning-border);
    background: var(--st-ai-warning-bg);
    color: var(--st-ai-warning-text);
  }

  .st-ai-close {
    display: inline-flex;
    width: 42px;
    height: 42px;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    border-radius: 999px;
    color: var(--st-text-secondary);
    transition:
      background-color 0.18s ease,
      color 0.18s ease;
  }

  .st-ai-close:hover {
    background: var(--st-bg-active);
    color: var(--st-text-primary);
  }

  .st-ai-header-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .st-ai-view-toggle {
    min-height: 30px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-ai-view-toggle:hover {
    border-color: var(--st-ai-accent-border-strong);
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent-deep);
  }

  .st-ai-body {
    display: flex;
    min-height: 0;
    flex: 1;
    flex-direction: column;
    gap: 16px;
    padding: 16px 18px 18px;
    overflow: hidden;
  }

  .st-ai-query-card,
  .st-ai-summary-card,
  .st-ai-section,
  .st-ai-empty,
  .st-ai-loading {
    border: 1px solid rgba(226, 232, 240, 0.78);
    border-radius: 22px;
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.97), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(167, 139, 250, 0.08), transparent 42%);
    box-shadow:
      0 14px 28px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-ai-query-card {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 18px;
  }

  .st-ai-query-card--scope {
    gap: 10px;
  }

  .st-ai-scope-head,
  .st-ai-scope-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .st-ai-scope-count {
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-secondary);
  }

  .st-ai-scope-btn {
    min-height: 28px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-ai-scope-btn:hover {
    border-color: var(--st-ai-accent-border-strong);
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent-deep);
  }

  .st-ai-scope-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    max-height: 148px;
    overflow-y: auto;
    padding-right: 2px;
  }

  .st-ai-scope-item {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 8px 10px;
    border-radius: 12px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    cursor: pointer;
  }

  .st-ai-scope-item:hover {
    border-color: var(--st-ai-accent-border);
    background: var(--st-ai-accent-light);
  }

  .st-ai-scope-checkbox {
    width: 14px;
    height: 14px;
    margin: 0;
  }

  .st-ai-scope-name {
    min-width: 0;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .st-ai-query-label,
  .st-ai-summary-label,
  .st-ai-stat-label {
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-ai-query-hint,
  .st-ai-summary-hint,
  .st-ai-stat-hint,
  .st-ai-section-desc,
  .st-ai-empty-desc,
  .st-ai-loading-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.6;
    color: var(--st-text-secondary);
  }

  .st-ai-focus-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .st-ai-focus-meta {
    font-size: 12px;
    color: var(--st-text-secondary);
  }

  .st-ai-query-input-wrap {
    position: relative;
    gap: 10px;
    padding: 6px;
    border: 1px solid var(--st-border-strong);
    border-radius: 18px;
    background: var(--st-bg-elevated);
  }

  .st-ai-query-icon {
    width: 16px;
    height: 16px;
    margin-left: 10px;
    color: var(--st-text-muted);
  }

  .st-ai-query-input {
    min-width: 0;
    flex: 1;
    border: none;
    background: transparent;
    color: var(--st-text-primary);
    font-size: 14px;
    outline: none;
    box-shadow: none;
  }

  .st-ai-query-input::placeholder {
    color: var(--st-text-muted);
  }

  .st-ai-query-input:focus,
  .st-ai-query-input:focus-visible {
    outline: none;
    border: none;
    box-shadow: none;
  }

  .st-ai-query-btn {
    min-height: 40px;
    padding: 0 14px;
    border-radius: 14px;
    background: var(--st-ai-accent-gradient);
    color: var(--st-text-on-brand);
    font-size: 12px;
    font-weight: 700;
    box-shadow: 0 12px 24px var(--st-ai-accent-shadow);
    transition:
      transform 0.18s ease,
      box-shadow 0.18s ease,
      opacity 0.18s ease;
  }

  .st-ai-query-btn:hover:not(:disabled) {
    transform: translateY(-1px);
    box-shadow: 0 16px 28px var(--st-ai-accent-shadow);
  }

  .st-ai-query-btn:disabled {
    opacity: 0.7;
    cursor: not-allowed;
  }

  .st-ai-summary-grid,
  .st-ai-stat-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .st-ai-summary-card,
  .st-ai-stat-card {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 16px;
  }

  .st-ai-summary-value,
  .st-ai-stat-value {
    font-size: 22px;
    font-weight: 700;
    line-height: 1.05;
    letter-spacing: -0.04em;
    color: var(--st-text-primary);
    font-variant-numeric: tabular-nums;
  }

  .st-ai-results {
    min-height: 0;
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 14px;
    overflow-y: auto;
    padding-right: 2px;
  }

  .st-ai-panel-inner--focus .st-ai-panel-header {
    padding: 14px 16px 12px;
  }

  .st-ai-panel-inner--focus .st-ai-desc,
  .st-ai-panel-inner--focus .st-ai-context-pills {
    display: none;
  }

  .st-ai-panel-inner--focus .st-ai-title {
    font-size: 20px;
    line-height: 1.2;
  }

  .st-ai-body--focus {
    gap: 12px;
    padding-top: 12px;
  }

  .st-ai-loading,
  .st-ai-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    min-height: 240px;
    padding: 24px;
    text-align: center;
  }

  .st-ai-loading-spinner {
    width: 42px;
    height: 42px;
    border-radius: 999px;
    border: 3px solid var(--st-ai-spinner-ring);
    border-top-color: var(--st-ai-accent);
    animation: st-ai-spin 0.9s linear infinite;
  }

  .st-ai-loading-title,
  .st-ai-empty-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-ai-empty-icon {
    display: inline-flex;
    width: 62px;
    height: 62px;
    align-items: center;
    justify-content: center;
    border-radius: 22px;
    background: var(--st-ai-accent-light);
    color: var(--st-ai-accent);
    box-shadow:
      0 18px 30px var(--st-ai-accent-shadow),
      inset 0 1px 0 rgba(255, 255, 255, 0.84);
  }

  .st-ai-section {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 16px;
  }

  .st-ai-section-title-wrap {
    display: flex;
    align-items: flex-start;
    gap: 10px;
  }

  .st-ai-section-icon {
    display: inline-flex;
    width: 36px;
    height: 36px;
    align-items: center;
    justify-content: center;
    border-radius: 14px;
    background: var(--st-ai-accent-light-alt);
    color: var(--st-ai-accent);
  }

  .st-ai-section-icon :deep(svg) {
    width: 16px;
    height: 16px;
  }

  .st-ai-section-title {
    font-size: 15px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-ai-section--warning .st-ai-section-icon {
    background: var(--st-error-light);
    color: var(--st-error);
  }

  .st-ai-section--success .st-ai-section-icon {
    background: var(--st-success-light);
    color: var(--st-success);
  }

  .st-ai-section--summary .st-ai-section-icon,
  .st-ai-section--stats .st-ai-section-icon,
  .st-ai-section--answer .st-ai-section-icon {
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-ai-rich-copy {
    padding: 14px 16px;
    border-radius: 16px;
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    font-size: 14px;
    line-height: 1.75;
  }

  .st-ai-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .st-ai-list li {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 12px 14px;
    border-radius: 16px;
    background: var(--st-bg-sunken);
  }

  .st-ai-list-index {
    display: inline-flex;
    width: 22px;
    height: 22px;
    flex-shrink: 0;
    align-items: center;
    justify-content: center;
    border-radius: 999px;
    background: var(--st-ai-accent-light-alt);
    color: var(--st-ai-accent);
    font-size: 11px;
    font-weight: 700;
  }

  .st-ai-list-text {
    font-size: 13px;
    line-height: 1.65;
    color: var(--st-text-primary);
  }

  .dark .st-ai-panel-inner {
    border-left-color: var(--st-border-strong);
    background:
      radial-gradient(circle at top left, rgba(124, 58, 237, 0.2), transparent 42%),
      linear-gradient(180deg, rgba(15, 23, 42, 0.98), rgba(15, 23, 42, 0.92));
    box-shadow: -22px 0 52px rgba(2, 6, 23, 0.3);
  }

  .dark .st-ai-panel-header {
    border-bottom-color: var(--st-border-strong);
    background:
      radial-gradient(circle at top left, rgba(124, 58, 237, 0.24), transparent 40%),
      linear-gradient(180deg, rgba(15, 23, 42, 0.98), rgba(15, 23, 42, 0.94));
  }

  .dark .st-ai-title,
  .dark .st-ai-summary-value,
  .dark .st-ai-stat-value,
  .dark .st-ai-loading-title,
  .dark .st-ai-empty-title,
  .dark .st-ai-section-title {
    color: var(--st-text-primary);
  }

  .dark .st-ai-desc,
  .dark .st-ai-query-hint,
  .dark .st-ai-summary-hint,
  .dark .st-ai-stat-hint,
  .dark .st-ai-section-desc,
  .dark .st-ai-empty-desc,
  .dark .st-ai-loading-desc,
  .dark .st-ai-query-input::placeholder {
    color: var(--st-text-muted);
  }

  .dark .st-ai-close {
    color: var(--st-text-muted);
  }

  .dark .st-ai-close:hover {
    background: var(--st-bg-active);
    color: var(--st-text-primary);
  }

  .dark .st-ai-view-toggle {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .dark .st-ai-view-toggle:hover {
    border-color: var(--st-ai-dark-accent);
    background: var(--st-ai-dark-hover-bg);
    color: var(--st-ai-dark-accent-text);
  }

  .dark .st-ai-query-card,
  .dark .st-ai-summary-card,
  .dark .st-ai-section,
  .dark .st-ai-empty,
  .dark .st-ai-loading {
    border-color: var(--st-border-strong);
    background:
      linear-gradient(180deg, rgba(15, 23, 42, 0.94), rgba(15, 23, 42, 0.88)),
      radial-gradient(circle at top left, rgba(124, 58, 237, 0.14), transparent 40%);
    box-shadow:
      0 18px 32px rgba(2, 6, 23, 0.22),
      inset 0 1px 0 rgba(148, 163, 184, 0.04);
  }

  .dark .st-ai-query-input-wrap,
  .dark .st-ai-rich-copy,
  .dark .st-ai-list li {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
  }

  .dark .st-ai-query-input,
  .dark .st-ai-rich-copy,
  .dark .st-ai-list-text {
    color: var(--st-text-secondary);
  }

  .dark .st-ai-focus-meta {
    color: var(--st-text-muted);
  }

  .dark .st-ai-scope-count,
  .dark .st-ai-scope-name {
    color: var(--st-text-secondary);
  }

  .dark .st-ai-scope-item,
  .dark .st-ai-scope-btn {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .dark .st-ai-scope-item:hover,
  .dark .st-ai-scope-btn:hover {
    border-color: var(--st-ai-dark-accent);
    background: var(--st-ai-dark-hover-bg);
    color: var(--st-ai-dark-accent-text);
  }

  .dark .st-ai-context-pill,
  .dark .st-ai-section-badge {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .dark .st-ai-empty-icon {
    background: var(--st-ai-dark-section-bg);
    color: var(--st-ai-dark-accent-text-soft);
  }

  .dark .st-ai-list-index {
    background: var(--st-ai-dark-section-bg-hover);
    color: var(--st-ai-dark-accent-text);
  }

  .dark .st-ai-loading-spinner {
    border-color: var(--st-ai-dark-border-accent);
    border-top-color: var(--st-ai-dark-accent);
  }

  .slide-right-enter-active,
  .slide-right-leave-active {
    transition: opacity 0.25s ease;
  }

  .slide-right-enter-active .st-ai-panel-inner,
  .slide-right-leave-active .st-ai-panel-inner {
    transition: transform 0.25s ease;
  }

  .slide-right-enter-from,
  .slide-right-leave-to {
    opacity: 0;
  }

  .slide-right-enter-from .st-ai-panel-inner,
  .slide-right-leave-to .st-ai-panel-inner {
    transform: translateX(40px);
  }

  @keyframes st-ai-spin {
    from {
      transform: rotate(0deg);
    }
    to {
      transform: rotate(360deg);
    }
  }

  @media (max-width: 768px) {
    .st-ai-panel-inner {
      width: 100%;
    }

    .st-ai-panel-header,
    .st-ai-body {
      padding-left: 16px;
      padding-right: 16px;
    }

    .st-ai-summary-grid,
    .st-ai-stat-grid {
      grid-template-columns: 1fr;
    }

    .st-ai-title-row {
      align-items: flex-start;
    }

    .st-ai-query-input-wrap {
      flex-wrap: wrap;
    }

    .st-ai-query-icon {
      display: none;
    }

    .st-ai-query-input,
    .st-ai-query-btn {
      width: 100%;
    }
  }
</style>
