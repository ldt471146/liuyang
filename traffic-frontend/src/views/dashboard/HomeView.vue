<template>
  <div class="page-shell">
    <div class="grid-4">
      <StatTile label="实时流量" :value="snapshot.totalFlow" helper="近 15 分钟累计车流" tone="primary" />
      <StatTile label="平均速度" :value="`${snapshot.avgSpeed ?? 0} km/h`" helper="当前路口平均速度" tone="sky" />
      <StatTile label="在线公交" :value="snapshot.onlineBuses" helper="当前在线车辆总数" tone="emerald" />
      <StatTile label="待处理预警" :value="snapshot.activeAlerts" helper="尚未处置的告警记录" tone="primary" />
    </div>

    <PanelCard title="运行脉搏" description="把当前健康度、数据新鲜度与异常入口收束到首页，方便值守人员快速判断">
      <div class="pulse-board">
        <div class="pulse-board__hero" :class="`pulse-board__hero--${pulseTone}`">
          <div class="pulse-board__eyebrow">
            <span>运行结论</span>
            <small>最近刷新 {{ formatDate(diagnostics.generatedAt) }}</small>
          </div>
          <strong>{{ pulseLabel }}</strong>
          <p>{{ pulseText }}</p>
          <div class="pulse-board__metrics">
            <article>
              <span>正常链路</span>
              <strong>{{ diagnostics.healthyCount ?? 0 }}</strong>
            </article>
            <article>
              <span>关注链路</span>
              <strong>{{ diagnostics.warnCount ?? 0 }}</strong>
            </article>
            <article>
              <span>异常链路</span>
              <strong>{{ diagnostics.errorCount ?? 0 }}</strong>
            </article>
          </div>
        </div>

        <div class="pulse-board__aside">
          <div class="pulse-board__tip">
            <div class="pulse-board__tip-head">
              <span>当前建议</span>
              <router-link class="pulse-board__link" to="/system/diagnostics">系统验证</router-link>
            </div>
            <strong>{{ diagnostics.recommendedActions[0] || '链路稳定，可直接演示核心模块。' }}</strong>
            <p>
              {{
                diagnostics.errorCount
                  ? '建议先处理异常链路，再进行地图和实时联动演示。'
                  : diagnostics.warnCount
                    ? '可以先演示主流程，再补充说明当前关注项。'
                    : '当前适合直接演示系统总览、信号调度、公交调度和预警中心。'
              }}
            </p>
          </div>

          <div class="pulse-board__status-grid">
            <article v-for="item in diagnostics.statuses.slice(0, 4)" :key="item.key">
              <div class="pulse-board__status-head">
                <span>{{ item.label }}</span>
                <strong :class="`status-${statusTone(item.level)}`">{{ statusLabel(item.level) }}</strong>
              </div>
              <p>{{ item.detail }}</p>
            </article>
          </div>
        </div>
      </div>
    </PanelCard>

    <div class="dashboard-layout">
      <AMapContainer
        :intersections="snapshot.intersections"
        :buses="snapshot.buses"
        title="全域运行态势"
        subtitle="统一查看路口、公交与优先通行状态，支持值守人员快速识别异常变化。"
      />

      <PanelCard title="运行摘要" description="聚合重点拥堵、调度动作与实时告警，帮助值守人员快速定位风险">
        <div class="summary-strip">
          <article class="summary-strip__card summary-strip__card--feature">
            <span>最拥堵路段</span>
            <strong>{{ snapshot.congestionTop5[0]?.roadSegmentName ?? '暂无' }}</strong>
            <p>拥堵指数 {{ snapshot.congestionTop5[0]?.indexValue ?? '--' }}，建议优先核查该路段周边路口。</p>
          </article>
          <article class="summary-strip__card">
            <span>信号调度</span>
            <strong>{{ snapshot.signalDispatches.length }}</strong>
            <p>最近周期 {{ snapshot.signalDispatches[0]?.suggestedCycle ?? '--' }} 秒</p>
          </article>
          <article class="summary-strip__card">
            <span>公交调度</span>
            <strong>{{ snapshot.busDispatches[0]?.action ?? '待生成' }}</strong>
            <p>{{ snapshot.busDispatches[0]?.detail ?? '系统将根据拥堵态势给出发车建议。' }}</p>
          </article>
          <article class="summary-strip__card">
            <span>告警压力</span>
            <strong>{{ snapshot.activeAlerts }}</strong>
            <p>当前待处理事件数量，适合配合预警中心联动演示。</p>
          </article>
        </div>

        <div class="summary-feed">
          <div class="summary-feed__head">
            <span>实时告警速览</span>
            <small>展示最近 3 条高优先级事件</small>
          </div>
          <div class="alert-stack">
            <article v-for="item in snapshot.alerts.slice(0, 3)" :key="item.id" class="alert-card">
              <em :class="`status-${statusTone(item.level)}`">{{ item.level }}</em>
              <div>
                <strong>{{ item.content }}</strong>
                <p>{{ item.location || '系统识别' }}</p>
              </div>
              <span>{{ formatDate(item.createdAt) }}</span>
            </article>
            <article v-if="!snapshot.alerts.length" class="alert-card alert-card--empty">
              <div>
                <strong>暂无新增告警</strong>
                <p>当前系统运行平稳，可直接演示地图、调度和历史记录。</p>
              </div>
            </article>
          </div>
        </div>
      </PanelCard>
    </div>

    <div class="board-grid">
      <PanelCard title="流量趋势" description="最近 8 个采样周期的车流变化，用于判断整体运行压力">
        <div class="trend-strip">
          <div v-for="point in snapshot.flowTrend" :key="point.label" class="trend-strip__item">
            <div class="trend-strip__bar">
              <span :style="{ height: `${Math.max(point.volume / trendMax * 100, 12)}%` }"></span>
            </div>
            <strong>{{ point.volume }}</strong>
            <small>{{ point.label }}</small>
          </div>
        </div>
      </PanelCard>

      <PanelCard title="拥堵 TOP5" description="按拥堵指数排序的重点路段，优先关注高等级风险">
        <div class="top-list">
          <div v-for="item in snapshot.congestionTop5" :key="item.roadSegmentId" class="top-list__row">
            <div>
              <strong>{{ item.roadSegmentName }}</strong>
              <p>{{ item.level }}</p>
            </div>
            <span>{{ item.indexValue }}</span>
          </div>
        </div>
      </PanelCard>
    </div>

    <div class="board-grid">
      <PanelCard title="信号调度记录" description="记录最新配时建议与触发原因，便于值守人员快速回看">
        <div class="timeline-list">
          <article v-for="item in snapshot.signalDispatches.slice(0, 6)" :key="item.id" class="timeline-list__row">
            <div>
              <strong>建议周期 {{ item.suggestedCycle ?? '--' }} 秒</strong>
              <p>{{ item.reason || '实时配时更新' }}</p>
            </div>
            <time>{{ formatDate(item.createdAt) }}</time>
          </article>
        </div>
      </PanelCard>

      <PanelCard title="公交协同记录" description="根据线路运行与拥堵状态形成的班次和绕行建议">
        <div class="timeline-list">
          <article v-for="item in snapshot.busDispatches.slice(0, 6)" :key="item.id" class="timeline-list__row">
            <div>
              <strong>{{ item.action || '维持班次' }}</strong>
              <p>{{ item.detail || '暂无说明' }}</p>
            </div>
            <time>{{ formatDate(item.createdAt) }}</time>
          </article>
        </div>
      </PanelCard>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive } from 'vue'

import type { DashboardSnapshot, MonitorDiagnostics } from '@/api/business'
import { getDashboardSnapshotApi, getMonitorDiagnosticsApi } from '@/api/business'
import AMapContainer from '@/components/AMapContainer.vue'
import PanelCard from '@/components/PanelCard.vue'
import StatTile from '@/components/StatTile.vue'
import { SimpleStompClient } from '@/utils/stomp'

const snapshot = reactive<DashboardSnapshot>({
  totalFlow: 0,
  avgSpeed: 0,
  activeAlerts: 0,
  onlineBuses: 0,
  flowTrend: [],
  congestionTop5: [],
  intersections: [],
  buses: [],
  alerts: [],
  signalDispatches: [],
  busDispatches: []
})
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
let unsubscribe: (() => void) | undefined
let stompClient: SimpleStompClient | undefined
let snapshotLoading = false
let diagnosticsLoading = false
const REFRESH_INTERVAL_MS = 10000

const trendMax = computed(() => Math.max(...snapshot.flowTrend.map((item) => item.volume), 1))
const pulseLevel = computed(() => {
  if (diagnostics.statuses.some((item) => item.level === 'ERROR')) return 'ERROR'
  if (diagnostics.statuses.some((item) => item.level === 'WARN')) return 'WARN'
  return 'HEALTHY'
})
const pulseTone = computed(() => statusTone(pulseLevel.value))
const pulseLabel = computed(() => {
  if (pulseLevel.value === 'ERROR') return '存在异常链路'
  if (pulseLevel.value === 'WARN') return '存在关注项'
  return '运行稳定'
})
const pulseText = computed(() => {
  if (pulseLevel.value === 'ERROR') return '建议立即进入系统验证页，优先排查红色链路和数据中断。'
  if (pulseLevel.value === 'WARN') return '当前存在轻度风险，建议查看接入新鲜度和预警积压情况。'
  return '核心链路已联动，实时接入、缓存和调度输出都在正常范围。'
})

onMounted(async () => {
  await Promise.all([loadSnapshot(), loadDiagnostics()])
  try {
    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
    stompClient = new SimpleStompClient(`${protocol}://${window.location.host}/ws`)
    unsubscribe = await stompClient.subscribe('/topic/dashboard', (payload: DashboardSnapshot) => {
      Object.assign(snapshot, payload)
    })
  } catch {
    // Polling remains as the fallback when WebSocket is unavailable.
  }
  timer = window.setInterval(() => {
    if (document.visibilityState === 'hidden') {
      return
    }
    const tasks: Array<Promise<unknown>> = [loadDiagnostics()]
    if (!stompClient?.isConnected()) {
      tasks.unshift(loadSnapshot())
    }
    void Promise.all(tasks)
  }, REFRESH_INTERVAL_MS)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
  if (unsubscribe) unsubscribe()
  stompClient?.disconnect()
})

async function loadSnapshot() {
  if (snapshotLoading) {
    return
  }
  snapshotLoading = true
  try {
    Object.assign(snapshot, await getDashboardSnapshotApi())
  } finally {
    snapshotLoading = false
  }
}

async function loadDiagnostics() {
  if (diagnosticsLoading) {
    return
  }
  diagnosticsLoading = true
  try {
    Object.assign(diagnostics, await getMonitorDiagnosticsApi())
  } finally {
    diagnosticsLoading = false
  }
}

function formatDate(value?: string) {
  if (!value) return '--'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
}

function statusTone(level?: string) {
  if (level === 'ERROR') return 'error'
  if (level === 'WARN') return 'warn'
  return 'healthy'
}

function statusLabel(level?: string) {
  if (level === 'ERROR') return '异常'
  if (level === 'WARN') return '关注'
  return '正常'
}
</script>

<style scoped>
.grid-4 {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.dashboard-layout,
.board-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 20px;
}

.pulse-board {
  display: grid;
  grid-template-columns: minmax(320px, 0.92fr) minmax(420px, 1.08fr);
  gap: 18px;
  align-items: stretch;
}

.pulse-board__hero,
.pulse-board__tip,
.pulse-board__status-grid article {
  padding: 20px;
  border-radius: 20px;
  border: 1px solid rgba(132, 146, 174, 0.14);
  background: rgba(255, 255, 255, 0.88);
}

.pulse-board__eyebrow,
.pulse-board__status-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.pulse-board__eyebrow span,
.pulse-board__eyebrow small,
.pulse-board__status-head span,
.pulse-board__tip-head span,
.pulse-board__metrics span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.pulse-board__eyebrow small {
  text-align: right;
}

.pulse-board__hero > strong {
  display: block;
  margin-top: 16px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 34px;
  line-height: 1;
}

.pulse-board__hero > p,
.pulse-board__status-grid p,
.pulse-board__tip p {
  margin: 12px 0 0;
  color: var(--text-secondary);
  line-height: 1.65;
}

.pulse-board__hero--healthy {
  background: linear-gradient(135deg, rgba(236, 253, 245, 0.95), rgba(219, 252, 231, 0.9));
}

.pulse-board__hero--warn {
  background: linear-gradient(135deg, rgba(255, 251, 235, 0.96), rgba(254, 243, 199, 0.92));
}

.pulse-board__hero--error {
  background: linear-gradient(135deg, rgba(255, 241, 242, 0.96), rgba(254, 226, 226, 0.92));
}

.pulse-board__metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.pulse-board__metrics article {
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(132, 146, 174, 0.12);
}

.pulse-board__metrics strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 28px;
  line-height: 1;
}

.status-healthy {
  color: #047857;
}

.status-warn {
  color: #b45309;
}

.status-error {
  color: #b91c1c;
}

.pulse-board__aside {
  display: grid;
  gap: 12px;
  align-content: start;
}

.pulse-board__tip {
  min-height: 0;
}

.pulse-board__tip-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.pulse-board__tip strong {
  display: block;
  margin-top: 14px;
  line-height: 1.65;
}

.pulse-board__status-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.pulse-board__status-grid article {
  padding: 16px 18px;
}

.pulse-board__status-grid strong {
  font-size: 13px;
}

.pulse-board__status-grid p {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 42px;
}

.pulse-board__link {
  padding: 10px 14px;
  border-radius: 999px;
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.14), rgba(14, 165, 233, 0.12));
  color: var(--accent);
  font-weight: 700;
  text-decoration: none;
  white-space: nowrap;
  text-align: center;
}

.summary-strip {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) repeat(3, minmax(0, 0.62fr));
  gap: 12px;
}

.summary-strip__card {
  padding: 16px 18px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(246, 248, 252, 0.92));
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.summary-strip__card--feature {
  background: linear-gradient(135deg, rgba(239, 246, 255, 0.98), rgba(224, 242, 254, 0.92));
}

.summary-strip__card span,
.summary-feed__head span,
.summary-feed__head small {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.summary-feed__head small {
  margin-top: 4px;
}

.summary-strip__card strong {
  display: block;
  margin-top: 8px;
  font-size: 18px;
}

.summary-strip__card p {
  margin: 8px 0 0;
  color: var(--text-secondary);
  font-size: 12px;
  line-height: 1.6;
}

.summary-feed {
  margin-top: 16px;
}

.summary-feed__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.alert-stack {
  display: grid;
  gap: 10px;
}

.alert-card,
.timeline-list__row,
.top-list__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 12px 14px;
  border-radius: 16px;
  background: var(--surface-muted);
}

.alert-card {
  align-items: flex-start;
}

.alert-card em {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 58px;
  padding: 7px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.76);
  font-size: 11px;
  font-style: normal;
  font-weight: 700;
}

.alert-card strong,
.timeline-list__row strong,
.top-list__row strong {
  display: block;
}

.alert-card p,
.timeline-list__row p,
.top-list__row p {
  margin: 6px 0 0;
  color: var(--text-secondary);
  font-size: 13px;
}

.alert-card span,
.timeline-list__row time,
.top-list__row span {
  color: var(--text-secondary);
  font-size: 12px;
}

.alert-card--empty {
  justify-content: flex-start;
}

.trend-strip {
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: 12px;
  min-height: 220px;
  align-items: end;
}

.trend-strip__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.trend-strip__bar {
  width: 100%;
  height: 150px;
  display: flex;
  align-items: end;
  justify-content: center;
  border-radius: 16px;
  background: linear-gradient(180deg, rgba(99, 102, 241, 0.08), rgba(14, 165, 233, 0.04));
}

.trend-strip__bar span {
  width: 72%;
  border-radius: 14px 14px 6px 6px;
  background: linear-gradient(180deg, #0ea5e9, #6366f1);
}

.trend-strip__item strong {
  font-family: 'Rajdhani', sans-serif;
  font-size: 24px;
}

.trend-strip__item small {
  color: var(--text-secondary);
}

.top-list,
.timeline-list {
  display: grid;
  gap: 12px;
}

@media (max-width: 1280px) {
  .grid-4,
  .dashboard-layout,
  .board-grid,
  .pulse-board,
  .summary-strip {
    grid-template-columns: 1fr;
  }

  .pulse-board__status-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .pulse-board__metrics,
  .pulse-board__status-grid {
    grid-template-columns: 1fr;
  }

  .pulse-board__tip-head,
  .pulse-board__eyebrow,
  .pulse-board__status-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
