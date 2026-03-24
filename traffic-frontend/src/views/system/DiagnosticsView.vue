<template>
  <div class="page-shell diagnostics-page">
    <section class="diagnostics-hero panel-card" :class="`diagnostics-hero--${heroTone}`">
      <div class="diagnostics-hero__copy">
        <span class="diagnostics-hero__eyebrow">运行诊断</span>
        <h2>系统验证台</h2>
        <p>
          把基础设施状态、数据接入新鲜度、调度输出与关键业务数量放到同一张面板里，方便你演示、定位问题和自查运行链路。
        </p>

      <div class="diagnostics-hero__tags">
        <span>{{ overallLabel }}</span>
        <span>最近刷新 {{ formatDate(diagnostics.generatedAt) }}</span>
        <span>{{ diagnostics.snapshotCached ? '快照已缓存' : '快照待生成' }}</span>
      </div>

      <div class="diagnostics-hero__actions">
        <button type="button" class="diagnostics-hero__button" :disabled="loading" @click="refreshNow">
          {{ loading ? '刷新中...' : '立即刷新' }}
        </button>
      </div>
    </div>

    <div class="diagnostics-hero__summary">
      <article>
        <span>当前总流量</span>
          <strong>{{ diagnostics.totalFlow }}</strong>
        </article>
        <article>
          <span>平均速度</span>
          <strong>{{ diagnostics.avgSpeed ?? 0 }} km/h</strong>
        </article>
        <article>
          <span>在线公交</span>
          <strong>{{ diagnostics.onlineBuses }}</strong>
        </article>
        <article>
          <span>待处置预警</span>
          <strong>{{ diagnostics.pendingAlertCount }}</strong>
        </article>
      </div>
    </section>

    <div class="diagnostics-strip">
      <article class="diagnostics-strip__card">
        <span>整体等级</span>
        <strong>{{ levelLabel(diagnostics.overallLevel) }}</strong>
        <p>用于快速判断当前更适合演示还是先排查链路</p>
      </article>
      <article class="diagnostics-strip__card">
        <span>正常链路</span>
        <strong>{{ diagnostics.healthyCount ?? 0 }}</strong>
        <p>基础设施、接入和调度输出正常的项目数</p>
      </article>
      <article class="diagnostics-strip__card">
        <span>关注链路</span>
        <strong>{{ diagnostics.warnCount ?? 0 }}</strong>
        <p>需要跟踪但不一定阻断演示的项目数</p>
      </article>
      <article class="diagnostics-strip__card">
        <span>异常链路</span>
        <strong>{{ diagnostics.errorCount ?? 0 }}</strong>
        <p>优先处理，否则会直接影响实时能力或数据完整性</p>
      </article>
    </div>

    <div class="diagnostics-grid">
      <PanelCard title="运行链路" description="把接入、缓存、调度和处置串成一条可读链路">
        <div class="pipeline-list">
          <article v-for="item in pipelineCards" :key="item.key" class="pipeline-card" :class="`pipeline-card--${levelTone(item.level)}`">
            <div class="pipeline-card__icon">{{ item.index }}</div>
            <div class="pipeline-card__body">
              <strong>{{ item.title }}</strong>
              <p>{{ item.detail }}</p>
            </div>
            <span>{{ levelLabel(item.level) }}</span>
          </article>
        </div>
      </PanelCard>

      <PanelCard title="重点提示" description="优先把注意力放在异常和告警积压上">
        <div class="attention-list">
          <article v-for="item in attentionStatuses" :key="item.key" class="attention-card" :class="`attention-card--${levelTone(item.level)}`">
            <strong>{{ item.label }}</strong>
            <p>{{ item.detail }}</p>
            <time>{{ formatDate(item.updatedAt) }}</time>
          </article>
          <article v-if="!attentionStatuses.length" class="attention-card attention-card--healthy">
            <strong>系统状态稳定</strong>
            <p>当前没有异常项，实时接入、调度输出和缓存状态都处于正常范围。</p>
            <time>{{ formatDate(diagnostics.generatedAt) }}</time>
          </article>
        </div>
      </PanelCard>
    </div>

    <PanelCard title="建议动作" description="当老师追问‘下一步怎么排查’时，可以直接按这里回答">
      <div class="action-list">
        <article v-for="(item, index) in recommendedActions" :key="`${index}-${item}`" class="action-card">
          <span>{{ String(index + 1).padStart(2, '0') }}</span>
          <p>{{ item }}</p>
        </article>
      </div>
    </PanelCard>

    <PanelCard title="状态矩阵" description="逐项查看基础设施、数据接入和调度输出的运行状态">
      <div class="status-matrix">
        <article v-for="item in diagnostics.statuses" :key="item.key" class="status-card" :class="`status-card--${levelTone(item.level)}`">
          <div class="status-card__head">
            <strong>{{ item.label }}</strong>
            <span>{{ levelLabel(item.level) }}</span>
          </div>
          <p>{{ item.detail }}</p>
          <time>{{ formatDate(item.updatedAt) }}</time>
        </article>
      </div>
    </PanelCard>

    <PanelCard title="业务规模" description="答辩时可以直接说明当前接入和治理规模">
      <div class="inventory-grid">
        <div class="inventory-card">
          <span>路口台账</span>
          <strong>{{ diagnostics.intersectionCount }}</strong>
          <p>参与实时监测和信号协同的路口数量</p>
        </div>
        <div class="inventory-card">
          <span>道路路段</span>
          <strong>{{ diagnostics.roadSegmentCount }}</strong>
          <p>用于拥堵指数计算和 TOP 路段排序</p>
        </div>
        <div class="inventory-card">
          <span>信号方案</span>
          <strong>{{ diagnostics.signalPlanCount }}</strong>
          <p>当前纳入调度策略的配时方案数量</p>
        </div>
        <div class="inventory-card">
          <span>公交线路</span>
          <strong>{{ diagnostics.busLineCount }}</strong>
          <p>参与公交协同和发车建议的线路规模</p>
        </div>
        <div class="inventory-card">
          <span>公交车辆</span>
          <strong>{{ diagnostics.busVehicleCount }}</strong>
          <p>具备实时位置和状态管理的车辆数量</p>
        </div>
        <div class="inventory-card">
          <span>预警规则</span>
          <strong>{{ diagnostics.alertRuleCount }}</strong>
          <p>负责异常识别和事件触发的规则数量</p>
        </div>
      </div>
    </PanelCard>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

import { getMonitorDiagnosticsApi, type DiagnosticStatusRecord, type MonitorDiagnostics } from '@/api/business'
import PanelCard from '@/components/PanelCard.vue'

const diagnostics = reactive<MonitorDiagnostics>({
  generatedAt: '',
  snapshotCached: false,
  totalFlow: 0,
  avgSpeed: 0,
  activeAlerts: 0,
  onlineBuses: 0,
  overallLevel: 'HEALTHY',
  healthyCount: 0,
  warnCount: 0,
  errorCount: 0,
  intersectionCount: 0,
  roadSegmentCount: 0,
  signalPlanCount: 0,
  busLineCount: 0,
  busVehicleCount: 0,
  alertRuleCount: 0,
  pendingAlertCount: 0,
  recommendedActions: [],
  statuses: []
})

let timer: number | undefined
const loading = ref(false)
const REFRESH_INTERVAL_MS = 15000

const overallLevel = computed(() => {
  if (diagnostics.statuses.some((item) => item.level === 'ERROR')) return 'ERROR'
  if (diagnostics.statuses.some((item) => item.level === 'WARN')) return 'WARN'
  return 'HEALTHY'
})

const heroTone = computed(() => levelTone(overallLevel.value))

const overallLabel = computed(() => {
  if (overallLevel.value === 'ERROR') return '当前存在异常，建议优先处理红色链路'
  if (overallLevel.value === 'WARN') return '当前存在关注项，建议查看黄色链路'
  return '系统运行稳定，核心链路处于健康状态'
})

const attentionStatuses = computed(() =>
  diagnostics.statuses.filter((item) => item.level !== 'HEALTHY').slice(0, 4)
)
const recommendedActions = computed(() =>
  diagnostics.recommendedActions.length
    ? diagnostics.recommendedActions
    : ['当前链路整体稳定，可直接演示系统总览、信号调度、公交调度和预警中心。']
)

const statusMap = computed<Record<string, DiagnosticStatusRecord>>(() =>
  diagnostics.statuses.reduce<Record<string, DiagnosticStatusRecord>>((result, item) => {
    result[item.key] = item
    return result
  }, {})
)

const pipelineCards = computed(() => [
  {
    key: 'ingestion',
    index: '01',
    title: '数据接入',
    level: dominantLevel(statusMap.value['traffic-flow'], statusMap.value['vehicle-gps']),
    detail: combineDetails(
      statusMap.value['traffic-flow']?.detail,
      statusMap.value['vehicle-gps']?.detail
    )
  },
  {
    key: 'infrastructure',
    index: '02',
    title: '缓存与基础设施',
    level: dominantLevel(statusMap.value.redis, statusMap.value.database, statusMap.value['dashboard-cache']),
    detail: combineDetails(
      statusMap.value.database?.detail,
      statusMap.value.redis?.detail,
      statusMap.value['dashboard-cache']?.detail
    )
  },
  {
    key: 'dispatch',
    index: '03',
    title: '调度输出',
    level: dominantLevel(statusMap.value['signal-dispatch'], statusMap.value['bus-dispatch']),
    detail: combineDetails(
      statusMap.value['signal-dispatch']?.detail,
      statusMap.value['bus-dispatch']?.detail
    )
  },
  {
    key: 'alert',
    index: '04',
    title: '告警处置',
    level: dominantLevel(statusMap.value['alert-center']),
    detail: statusMap.value['alert-center']?.detail || '当前未生成告警状态。'
  }
])

onMounted(async () => {
  await loadDiagnostics()
  timer = window.setInterval(() => {
    if (document.visibilityState === 'hidden') {
      return
    }
    void loadDiagnostics()
  }, REFRESH_INTERVAL_MS)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})

async function loadDiagnostics() {
  if (loading.value) return
  loading.value = true
  try {
    Object.assign(diagnostics, await getMonitorDiagnosticsApi())
  } finally {
    loading.value = false
  }
}

async function refreshNow() {
  await loadDiagnostics()
}

function dominantLevel(...items: Array<DiagnosticStatusRecord | undefined>) {
  if (items.some((item) => item?.level === 'ERROR')) return 'ERROR'
  if (items.some((item) => item?.level === 'WARN')) return 'WARN'
  return 'HEALTHY'
}

function combineDetails(...details: Array<string | undefined>) {
  const text = details.filter(Boolean).slice(0, 2).join(' ')
  return text || '当前链路未返回诊断详情。'
}

function levelTone(level?: string) {
  if (level === 'ERROR') return 'error'
  if (level === 'WARN') return 'warn'
  return 'healthy'
}

function levelLabel(level?: string) {
  if (level === 'ERROR') return '异常'
  if (level === 'WARN') return '关注'
  return '正常'
}

function formatDate(value?: string) {
  if (!value) return '--'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  }).format(new Date(value))
}
</script>

<style scoped>
.diagnostics-page {
  gap: 22px;
}

.diagnostics-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.22fr) minmax(360px, 0.92fr);
  gap: 24px;
  padding: 28px;
  position: relative;
  overflow: hidden;
}

.diagnostics-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  opacity: 0.92;
}

.diagnostics-hero--healthy::before {
  background:
    radial-gradient(circle at top left, rgba(16, 185, 129, 0.18), transparent 34%),
    radial-gradient(circle at bottom right, rgba(14, 165, 233, 0.12), transparent 28%);
}

.diagnostics-hero--warn::before {
  background:
    radial-gradient(circle at top left, rgba(245, 158, 11, 0.2), transparent 34%),
    radial-gradient(circle at bottom right, rgba(251, 191, 36, 0.12), transparent 28%);
}

.diagnostics-hero--error::before {
  background:
    radial-gradient(circle at top left, rgba(239, 68, 68, 0.2), transparent 34%),
    radial-gradient(circle at bottom right, rgba(248, 113, 113, 0.12), transparent 28%);
}

.diagnostics-hero > * {
  position: relative;
}

.diagnostics-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.08);
  color: var(--text-primary);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.diagnostics-hero__copy h2 {
  margin: 16px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 40px;
  line-height: 0.96;
}

.diagnostics-hero__copy p {
  margin: 0;
  max-width: 760px;
  color: var(--text-secondary);
  line-height: 1.8;
}

.diagnostics-hero__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.diagnostics-hero__tags span {
  padding: 9px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.74);
  border: 1px solid rgba(132, 146, 174, 0.14);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.diagnostics-hero__actions {
  margin-top: 18px;
}

.diagnostics-hero__button {
  padding: 12px 18px;
  border: 0;
  border-radius: 999px;
  background: linear-gradient(135deg, rgba(15, 23, 42, 0.92), rgba(30, 41, 59, 0.88));
  color: #fff;
  font-weight: 700;
  cursor: pointer;
}

.diagnostics-hero__button:disabled {
  cursor: progress;
  opacity: 0.72;
}

.diagnostics-hero__summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.diagnostics-hero__summary article {
  padding: 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.diagnostics-hero__summary span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.diagnostics-hero__summary strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 28px;
  line-height: 1;
}

.diagnostics-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 0.8fr);
  gap: 20px;
}

.diagnostics-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.diagnostics-strip__card {
  padding: 18px;
  border-radius: 20px;
  border: 1px solid rgba(132, 146, 174, 0.14);
  background: rgba(255, 255, 255, 0.88);
}

.diagnostics-strip__card span,
.action-card span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.diagnostics-strip__card strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 30px;
  line-height: 1;
}

.diagnostics-strip__card p {
  margin: 10px 0 0;
  color: var(--text-secondary);
  line-height: 1.65;
}

.pipeline-list,
.attention-list,
.action-list {
  display: grid;
  gap: 14px;
}

.pipeline-card,
.attention-card,
.status-card,
.inventory-card,
.diagnostics-strip__card,
.action-card {
  border-radius: 20px;
  border: 1px solid rgba(132, 146, 174, 0.14);
  background: rgba(255, 255, 255, 0.88);
}

.pipeline-card {
  display: grid;
  grid-template-columns: 54px minmax(0, 1fr) auto;
  gap: 14px;
  align-items: center;
  padding: 18px;
}

.pipeline-card__icon {
  width: 54px;
  height: 54px;
  display: grid;
  place-items: center;
  border-radius: 18px;
  background: rgba(15, 23, 42, 0.05);
  font-family: 'Rajdhani', sans-serif;
  font-size: 24px;
  font-weight: 700;
}

.pipeline-card__body strong,
.attention-card strong,
.status-card__head strong,
.inventory-card strong {
  display: block;
}

.pipeline-card__body p,
.attention-card p,
.status-card p,
.inventory-card p {
  margin: 7px 0 0;
  color: var(--text-secondary);
  line-height: 1.65;
}

.pipeline-card span,
.status-card__head span {
  font-size: 12px;
  font-weight: 700;
}

.attention-card,
.status-card {
  padding: 18px;
}

.action-card {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr);
  gap: 14px;
  align-items: start;
  padding: 18px;
}

.action-card span {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  background: rgba(15, 23, 42, 0.06);
  font-family: 'Rajdhani', sans-serif;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.action-card p {
  margin: 0;
  color: var(--text-secondary);
  line-height: 1.75;
}

.attention-card time,
.status-card time {
  display: block;
  margin-top: 12px;
  color: var(--text-tertiary);
  font-size: 12px;
}

.status-matrix {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.status-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.inventory-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.inventory-card {
  padding: 18px;
}

.inventory-card span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.inventory-card strong {
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 32px;
  line-height: 1;
}

.pipeline-card--healthy,
.attention-card--healthy,
.status-card--healthy {
  box-shadow: inset 0 0 0 1px rgba(16, 185, 129, 0.06);
}

.pipeline-card--warn,
.attention-card--warn,
.status-card--warn {
  box-shadow: inset 0 0 0 1px rgba(245, 158, 11, 0.08);
}

.pipeline-card--error,
.attention-card--error,
.status-card--error {
  box-shadow: inset 0 0 0 1px rgba(239, 68, 68, 0.08);
}

.pipeline-card--healthy span,
.attention-card--healthy strong,
.status-card--healthy .status-card__head span {
  color: #047857;
}

.pipeline-card--warn span,
.attention-card--warn strong,
.status-card--warn .status-card__head span {
  color: #b45309;
}

.pipeline-card--error span,
.attention-card--error strong,
.status-card--error .status-card__head span {
  color: #b91c1c;
}

@media (max-width: 1320px) {
  .diagnostics-hero,
  .diagnostics-grid,
  .diagnostics-strip,
  .inventory-grid,
  .status-matrix {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .diagnostics-hero__summary {
    grid-template-columns: 1fr;
  }

  .pipeline-card {
    grid-template-columns: 1fr;
  }

  .diagnostics-hero {
    padding: 22px;
  }

  .diagnostics-hero__copy h2 {
    font-size: 34px;
  }
}
</style>
