<template>
  <div class="project-health">
    <div class="health-header">
      <h2>项目健康度</h2>
      <div class="header-actions">
        <button class="refresh-btn" :disabled="isLoading" @click="refreshHealth">
          <i :class="['fas', isLoading ? 'fa-spinner fa-spin' : 'fa-sync-alt']"></i>
          刷新
        </button>
      </div>
    </div>

    <!-- Health Score Card -->
    <div class="score-card">
      <div class="score-circle" :class="healthLevel">
        <svg viewBox="0 0 120 120">
          <circle cx="60" cy="60" r="54" fill="none" stroke="#e5e7eb" stroke-width="8" />
          <circle
            cx="60"
            cy="60"
            r="54"
            fill="none"
            :stroke="healthColor"
            stroke-width="8"
            stroke-linecap="round"
            :stroke-dasharray="circumference"
            :stroke-dashoffset="circumference - (circumference * healthScore) / 100"
            transform="rotate(-90 60 60)"
          />
        </svg>
        <div class="score-value">
          <span class="score-number">{{ healthScore }}</span>
          <span class="score-label">健康分</span>
        </div>
      </div>
      <div class="score-details">
        <div v-for="metric in healthMetrics" :key="metric.name" class="detail-item">
          <div class="detail-header">
            <span class="detail-name">{{ metric.name }}</span>
            <span :class="['detail-value', metric.level]">{{ metric.value }}%</span>
          </div>
          <div class="detail-bar">
            <div
              class="detail-fill"
              :class="metric.level"
              :style="{ width: `${metric.value}%` }"
            ></div>
          </div>
        </div>
      </div>
    </div>

    <!-- Risk Alerts -->
    <div class="risk-section">
      <h3>
        <i class="fas fa-exclamation-triangle"></i>
        风险预警
        <span v-if="risks.length > 0" class="risk-count">{{ risks.length }}</span>
      </h3>
      <div v-if="risks.length === 0" class="empty-risks">
        <i class="fas fa-shield-alt"></i>
        <p>暂无风险预警</p>
      </div>
      <div v-for="risk in risks" :key="risk.id" :class="['risk-card', risk.severity]">
        <div class="risk-header">
          <span :class="['severity-badge', risk.severity]">
            {{ risk.severity === 'high' ? '高' : risk.severity === 'medium' ? '中' : '低' }}
          </span>
          <span class="risk-title">{{ risk.title }}</span>
        </div>
        <p class="risk-description">{{ risk.description }}</p>
        <div class="risk-meta">
          <span>
            <i class="fas fa-calendar"></i>
            {{ formatDate(risk.detectedAt) }}
          </span>
          <span>
            <i class="fas fa-chart-line"></i>
            影响概率: {{ risk.probability }}%
          </span>
        </div>
        <div v-if="risk.suggestion" class="risk-suggestion">
          <i class="fas fa-lightbulb"></i>
          {{ risk.suggestion }}
        </div>
      </div>
    </div>

    <!-- AI Predictions -->
    <div class="predictions-section">
      <h3>
        <i class="fas fa-crystal-ball"></i>
        AI 预测
      </h3>
      <div class="prediction-cards">
        <div class="prediction-card">
          <div class="prediction-icon schedule">
            <i class="fas fa-calendar-check"></i>
          </div>
          <div class="prediction-info">
            <span class="prediction-label">预计完成日期</span>
            <span class="prediction-value">
              {{ predictions.estimatedCompletion || '计算中...' }}
            </span>
            <span :class="['prediction-delta', predictions.scheduleStatus]">
              {{ predictions.scheduleDelta || '' }}
            </span>
          </div>
        </div>
        <div class="prediction-card">
          <div class="prediction-icon budget">
            <i class="fas fa-dollar-sign"></i>
          </div>
          <div class="prediction-info">
            <span class="prediction-label">预计预算使用</span>
            <span class="prediction-value">{{ predictions.estimatedBudget || '计算中...' }}</span>
            <span :class="['prediction-delta', predictions.budgetStatus]">
              {{ predictions.budgetDelta || '' }}
            </span>
          </div>
        </div>
        <div class="prediction-card">
          <div class="prediction-icon quality">
            <i class="fas fa-star"></i>
          </div>
          <div class="prediction-info">
            <span class="prediction-label">质量评分预测</span>
            <span class="prediction-value">{{ predictions.qualityScore || '计算中...' }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- AI Recommendations -->
    <div class="recommendations-section">
      <h3>
        <i class="fas fa-robot"></i>
        AI 建议
      </h3>
      <div v-for="rec in recommendations" :key="rec.id" class="recommendation-card">
        <div :class="['rec-icon', rec.type]">
          <i :class="rec.icon"></i>
        </div>
        <div class="rec-content">
          <div class="rec-title">{{ rec.title }}</div>
          <div class="rec-description">{{ rec.description }}</div>
          <div class="rec-actions">
            <button class="apply-btn" @click="applyRecommendation(rec)">
              <i class="fas fa-check"></i>
              采纳
            </button>
            <button class="dismiss-btn" @click="dismissRecommendation(rec.id)">忽略</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { projectHealthApi } from '@/api'
  import { formatDate as _formatDate } from '@/utils/formatters'

  const props = defineProps({ projectId: { type: [String, Number], required: true } })

  const isLoading = ref(false)
  const healthScore = ref(0)
  const healthMetrics = ref([])
  const risks = ref([])
  const predictions = ref({})
  const recommendations = ref([])
  const circumference = 2 * Math.PI * 54

  const healthLevel = computed(() => {
    if (healthScore.value >= 80) return 'good'
    if (healthScore.value >= 60) return 'warning'
    return 'danger'
  })

  const healthColor = computed(() => {
    if (healthScore.value >= 80) return '#10b981'
    if (healthScore.value >= 60) return '#f59e0b'
    return '#ef4444'
  })

  const formatDate = date => (date ? _formatDate(date) : '')

  const refreshHealth = async () => {
    isLoading.value = true
    try {
      const [healthRes, risksRes, predictionsRes, recsRes] = await Promise.all([
        projectHealthApi.getHealthScore(props.projectId),
        projectHealthApi.getRisks(props.projectId),
        projectHealthApi.getPredictions(props.projectId),
        projectHealthApi.getRecommendations(props.projectId),
      ])

      const health = healthRes.data || healthRes
      healthScore.value = health.score || 75
      healthMetrics.value = health.metrics || [
        { name: '进度', value: 72, level: 'warning' },
        { name: '质量', value: 85, level: 'good' },
        { name: '预算', value: 68, level: 'warning' },
        { name: '团队', value: 90, level: 'good' },
      ]

      risks.value = risksRes.data || risksRes || []
      predictions.value = predictionsRes.data || predictionsRes || {}
      recommendations.value = recsRes.data || recsRes || []
    } catch (error) {
      console.error('Failed to load health data:', error)
      // Fallback demo data
      healthScore.value = 75
      healthMetrics.value = [
        { name: '进度', value: 72, level: 'warning' },
        { name: '质量', value: 85, level: 'good' },
        { name: '预算', value: 68, level: 'warning' },
        { name: '团队', value: 90, level: 'good' },
      ]
    } finally {
      isLoading.value = false
    }
  }

  const applyRecommendation = rec => {
    recommendations.value = recommendations.value.filter(r => r.id !== rec.id)
  }

  const dismissRecommendation = id => {
    recommendations.value = recommendations.value.filter(r => r.id !== id)
  }

  onMounted(() => {
    refreshHealth()
  })
</script>

<style scoped>
  .project-health {
    padding: 24px;
  }
  .health-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 24px;
  }
  .health-header h2 {
    margin: 0;
    font-size: 20px;
    font-weight: 600;
  }
  .refresh-btn {
    padding: 8px 16px;
    border: 1px solid #e5e7eb;
    background: white;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 6px;
  }
  .refresh-btn:hover {
    background: #f3f4f6;
  }

  .score-card {
    display: flex;
    gap: 32px;
    padding: 24px;
    background: white;
    border-radius: 12px;
    border: 1px solid #e5e7eb;
    margin-bottom: 24px;
  }
  .score-circle {
    position: relative;
    width: 120px;
    height: 120px;
    flex-shrink: 0;
  }
  .score-circle svg {
    width: 100%;
    height: 100%;
  }
  .score-value {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    text-align: center;
  }
  .score-number {
    display: block;
    font-size: 32px;
    font-weight: 700;
  }
  .score-label {
    font-size: 12px;
    color: #6b7280;
  }
  .score-circle.good .score-number {
    color: #10b981;
  }
  .score-circle.warning .score-number {
    color: #f59e0b;
  }
  .score-circle.danger .score-number {
    color: #ef4444;
  }
  .score-details {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 12px;
    justify-content: center;
  }
  .detail-header {
    display: flex;
    justify-content: space-between;
    margin-bottom: 4px;
  }
  .detail-name {
    font-size: 14px;
    color: #374151;
  }
  .detail-value {
    font-size: 14px;
    font-weight: 600;
  }
  .detail-value.good {
    color: #10b981;
  }
  .detail-value.warning {
    color: #f59e0b;
  }
  .detail-value.danger {
    color: #ef4444;
  }
  .detail-bar {
    height: 6px;
    background: #e5e7eb;
    border-radius: 3px;
    overflow: hidden;
  }
  .detail-fill {
    height: 100%;
    border-radius: 3px;
    transition: width 0.5s ease;
  }
  .detail-fill.good {
    background: #10b981;
  }
  .detail-fill.warning {
    background: #f59e0b;
  }
  .detail-fill.danger {
    background: #ef4444;
  }

  .risk-section,
  .predictions-section,
  .recommendations-section {
    margin-bottom: 24px;
  }
  .risk-section h3,
  .predictions-section h3,
  .recommendations-section h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    margin: 0 0 16px;
  }
  .risk-count {
    background: #ef4444;
    color: white;
    font-size: 12px;
    padding: 2px 8px;
    border-radius: 10px;
  }
  .empty-risks {
    text-align: center;
    padding: 32px;
    color: #9ca3af;
    background: white;
    border-radius: 8px;
    border: 1px solid #e5e7eb;
  }
  .empty-risks i {
    font-size: 32px;
    margin-bottom: 8px;
    color: #10b981;
  }
  .risk-card {
    padding: 16px;
    background: white;
    border-radius: 8px;
    border: 1px solid #e5e7eb;
    margin-bottom: 12px;
    border-left: 4px solid;
  }
  .risk-card.high {
    border-left-color: #ef4444;
  }
  .risk-card.medium {
    border-left-color: #f59e0b;
  }
  .risk-card.low {
    border-left-color: #3b82f6;
  }
  .risk-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }
  .severity-badge {
    padding: 2px 8px;
    border-radius: 4px;
    font-size: 12px;
    font-weight: 600;
  }
  .severity-badge.high {
    background: #fef2f2;
    color: #ef4444;
  }
  .severity-badge.medium {
    background: #fffbeb;
    color: #f59e0b;
  }
  .severity-badge.low {
    background: #eff6ff;
    color: #3b82f6;
  }
  .risk-title {
    font-weight: 500;
  }
  .risk-description {
    font-size: 14px;
    color: #6b7280;
    margin: 0 0 8px;
  }
  .risk-meta {
    display: flex;
    gap: 16px;
    font-size: 12px;
    color: #9ca3af;
    margin-bottom: 8px;
  }
  .risk-meta i {
    margin-right: 4px;
  }
  .risk-suggestion {
    padding: 8px 12px;
    background: #fffbeb;
    border-radius: 6px;
    font-size: 13px;
    color: #92400e;
  }
  .risk-suggestion i {
    margin-right: 6px;
    color: #f59e0b;
  }

  .prediction-cards {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
    gap: 16px;
  }
  .prediction-card {
    display: flex;
    gap: 16px;
    padding: 20px;
    background: white;
    border-radius: 8px;
    border: 1px solid #e5e7eb;
  }
  .prediction-icon {
    width: 48px;
    height: 48px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
  }
  .prediction-icon.schedule {
    background: #dbeafe;
    color: #3b82f6;
  }
  .prediction-icon.budget {
    background: #d1fae5;
    color: #10b981;
  }
  .prediction-icon.quality {
    background: #fef3c7;
    color: #f59e0b;
  }
  .prediction-info {
    flex: 1;
  }
  .prediction-label {
    display: block;
    font-size: 12px;
    color: #6b7280;
    margin-bottom: 4px;
  }
  .prediction-value {
    display: block;
    font-size: 18px;
    font-weight: 600;
    color: #111827;
  }
  .prediction-delta {
    font-size: 12px;
  }
  .prediction-delta.on-track {
    color: #10b981;
  }
  .prediction-delta.at-risk {
    color: #f59e0b;
  }
  .prediction-delta.delayed {
    color: #ef4444;
  }

  .recommendation-card {
    display: flex;
    gap: 16px;
    padding: 16px;
    background: white;
    border-radius: 8px;
    border: 1px solid #e5e7eb;
    margin-bottom: 12px;
  }
  .rec-icon {
    width: 40px;
    height: 40px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }
  .rec-icon.optimization {
    background: #dbeafe;
    color: #3b82f6;
  }
  .rec-icon.warning {
    background: #fef3c7;
    color: #f59e0b;
  }
  .rec-icon.improvement {
    background: #d1fae5;
    color: #10b981;
  }
  .rec-content {
    flex: 1;
  }
  .rec-title {
    font-weight: 500;
    margin-bottom: 4px;
  }
  .rec-description {
    font-size: 14px;
    color: #6b7280;
    margin-bottom: 12px;
  }
  .rec-actions {
    display: flex;
    gap: 8px;
  }
  .apply-btn {
    padding: 6px 12px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 13px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 4px;
  }
  .apply-btn:hover {
    background: #2563eb;
  }
  .dismiss-btn {
    padding: 6px 12px;
    background: white;
    color: #6b7280;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 13px;
    cursor: pointer;
  }
  .dismiss-btn:hover {
    background: #f3f4f6;
  }
</style>
