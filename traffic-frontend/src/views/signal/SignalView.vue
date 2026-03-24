<template>
  <div class="page-shell signal-page">
    <section class="ops-hero panel-card">
      <div class="ops-hero__copy">
        <span class="ops-hero__eyebrow">信号协同</span>
        <h2>信号调度中心</h2>
        <p>
          聚合重点路口、配时建议和信号运行记录，帮助值守人员快速识别高流量节点、周期波动和处置结果。
        </p>
        <div class="ops-hero__tags">
          <span>{{ intersections.length }} 个路口接入</span>
          <span>{{ activePlanCount }} 个方案启用</span>
          <span>{{ busyIntersectionCount }} 个高流量节点</span>
        </div>
      </div>

      <div class="ops-hero__summary">
        <div>
          <span>当前主控路口</span>
          <strong>{{ busiestIntersections[0]?.name ?? '暂无主控节点' }}</strong>
        </div>
        <div>
          <span>建议周期均值</span>
          <strong>{{ averageCycle }} 秒</strong>
        </div>
        <div>
          <span>最近一次调度</span>
          <strong>{{ formatDate(snapshot.signalDispatches[0]?.createdAt) }}</strong>
        </div>
      </div>
    </section>

    <section class="ops-strip panel-card">
      <div class="ops-strip__head">
        <div>
          <span>运行指针</span>
          <strong>把路口活跃度、周期压力和方案状态收在一条指挥带里。</strong>
        </div>
      </div>
      <div class="signal-page__stats">
        <StatTile label="在线路口" :value="activeIntersectionCount" helper="处于启用状态的路口数" tone="primary" />
        <StatTile label="繁忙节点" :value="busyIntersectionCount" helper="实时流量大于等于 200 的路口" tone="sky" />
        <StatTile label="平均周期" :value="`${averageCycle} s`" helper="根据实时配时建议计算的均值" tone="emerald" />
        <StatTile label="启用方案" :value="activePlanCount" helper="当前参与调度的配时方案" tone="primary" />
      </div>
    </section>

    <div class="signal-stage">
      <AMapContainer
        class="signal-stage__map"
        :intersections="snapshot.intersections"
        title="路口调度大盘"
        subtitle="支持大屏查看，优先关注路口分布、流量变化和周期调整趋势。"
        :min-height="580"
      />

      <div class="signal-stage__side">
        <PanelCard title="重点路口" description="按实时流量排序，辅助判断拥堵程度与配时压力">
          <div class="focus-list">
            <article v-for="item in busiestIntersections.slice(0, 4)" :key="item.id" class="focus-card">
              <div class="focus-card__head">
                <div>
                  <strong>{{ item.name }}</strong>
                  <p>{{ item.phaseCount }} 相位 · {{ item.status === 1 ? '启用' : '停用' }}</p>
                </div>
                <TrafficLight :state="signalLampState(item.suggestedCycle)" />
              </div>

              <div class="focus-card__metrics">
                <div>
                  <span>实时流量</span>
                  <strong>{{ item.currentVolume ?? 0 }}</strong>
                </div>
                <div>
                  <span>平均速度</span>
                  <strong>{{ item.avgSpeed ?? 0 }} km/h</strong>
                </div>
                <div>
                  <span>建议周期</span>
                  <strong>{{ item.suggestedCycle ?? '--' }} s</strong>
                </div>
              </div>
            </article>
          </div>
        </PanelCard>

        <PanelCard title="信号运行记录" description="重点展示调度原因与建议周期变化，便于快速追踪处置结果">
          <div class="dispatch-feed">
            <article
              v-for="item in snapshot.signalDispatches.slice(0, 6)"
              :key="item.id"
              class="dispatch-feed__item"
              :class="dispatchToneClass(item.suggestedCycle)"
            >
              <div>
                <strong>建议周期 {{ item.suggestedCycle ?? '--' }} 秒</strong>
                <p>{{ item.reason || '实时流量触发自动调度' }}</p>
              </div>
              <time>{{ formatDate(item.createdAt) }}</time>
            </article>
          </div>
        </PanelCard>
      </div>
    </div>

    <PanelCard title="运维工作台" description="集中维护路口台账与配时方案，保持上方调度视图聚焦运行判断">
      <el-tabs v-model="workspaceTab" class="workspace-tabs">
        <el-tab-pane label="路口维护" name="intersections">
          <div class="table-toolbar">
            <div class="table-toolbar__actions">
              <el-input v-model="keyword" placeholder="搜索路口名称" clearable @keyup.enter="loadIntersections" />
              <el-button @click="loadIntersections">查询</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button type="primary" @click="openIntersectionCreate">新增路口</el-button>
            </div>
          </div>

          <el-table :data="mergedIntersections">
            <el-table-column prop="name" label="路口" min-width="180" />
            <el-table-column prop="phaseCount" label="相位数" width="90" />
            <el-table-column prop="currentVolume" label="实时流量" width="110" />
            <el-table-column prop="avgSpeed" label="平均速度" width="110" />
            <el-table-column label="信号状态" width="120">
              <template #default="{ row }">
                <TrafficLight :state="signalLampState(row.suggestedCycle)" />
              </template>
            </el-table-column>
            <el-table-column prop="suggestedCycle" label="建议周期" width="110" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openIntersectionEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteIntersection(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="方案维护" name="plans">
          <div class="table-toolbar">
            <div class="table-toolbar__actions">
              <el-button @click="loadPlans">刷新</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button type="primary" @click="openPlanCreate">新增方案</el-button>
            </div>
          </div>

          <el-table :data="plans">
            <el-table-column prop="intersectionId" label="路口 ID" width="100" />
            <el-table-column prop="planType" label="方案类型" width="130" />
            <el-table-column prop="cycleLength" label="周期" width="100" />
            <el-table-column prop="greenRatio" label="绿信比" width="100" />
            <el-table-column prop="phaseConfig" label="相位配置" min-width="220" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="status-pill" :class="row.isActive === 1 ? 'status-pill--active' : 'status-pill--inactive'">
                  {{ row.isActive === 1 ? '启用' : '停用' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openPlanEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeletePlan(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </PanelCard>

    <el-dialog v-model="intersectionDialog" :title="intersectionForm.id ? '编辑路口' : '新增路口'" width="520px">
      <el-form label-position="top">
        <el-form-item label="路口名称"><el-input v-model="intersectionForm.name" /></el-form-item>
        <el-form-item label="经度"><el-input-number v-model="intersectionForm.lng" :precision="6" :step="0.0001" /></el-form-item>
        <el-form-item label="纬度"><el-input-number v-model="intersectionForm.lat" :precision="6" :step="0.0001" /></el-form-item>
        <el-form-item label="相位数"><el-input-number v-model="intersectionForm.phaseCount" :min="2" :max="8" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="intersectionForm.status">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="intersectionDialog = false">取消</el-button>
        <el-button type="primary" @click="submitIntersection">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="planDialog" :title="planForm.id ? '编辑方案' : '新增方案'" width="560px">
      <el-form label-position="top">
        <el-form-item label="所属路口">
          <el-select v-model="planForm.intersectionId">
            <el-option v-for="item in intersections" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="方案类型"><el-input v-model="planForm.planType" /></el-form-item>
        <el-form-item label="周期"><el-input-number v-model="planForm.cycleLength" :min="30" :max="180" /></el-form-item>
        <el-form-item label="绿信比"><el-input-number v-model="planForm.greenRatio" :min="0.1" :max="0.95" :step="0.05" /></el-form-item>
        <el-form-item label="相位配置"><el-input v-model="planForm.phaseConfig" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="启用">
          <el-select v-model="planForm.isActive">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="planDialog = false">取消</el-button>
        <el-button type="primary" @click="submitPlan">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

import {
  createIntersectionApi,
  createSignalPlanApi,
  deleteIntersectionApi,
  deleteSignalPlanApi,
  getDashboardSnapshotApi,
  getIntersectionsApi,
  getSignalPlansApi,
  updateIntersectionApi,
  updateSignalPlanApi,
  type DashboardSnapshot,
  type IntersectionPayload,
  type IntersectionRealtime,
  type SignalPlanPayload,
  type SignalPlanRecord
} from '@/api/business'
import AMapContainer from '@/components/AMapContainer.vue'
import PanelCard from '@/components/PanelCard.vue'
import StatTile from '@/components/StatTile.vue'
import TrafficLight from '@/components/TrafficLight.vue'

const intersections = ref<IntersectionRealtime[]>([])
const plans = ref<SignalPlanRecord[]>([])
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
const keyword = ref('')
const workspaceTab = ref('intersections')
const intersectionDialog = ref(false)
const planDialog = ref(false)
let timer: number | undefined
let snapshotLoading = false
const REFRESH_INTERVAL_MS = 10000

const intersectionForm = reactive<IntersectionPayload & { id?: number }>({
  name: '',
  lng: 121.47,
  lat: 31.23,
  phaseCount: 4,
  status: 1
})

const planForm = reactive<SignalPlanPayload & { id?: number }>({
  intersectionId: 0,
  planType: 'ADAPTIVE',
  phaseConfig: '{"phases":4}',
  cycleLength: 80,
  greenRatio: 0.55,
  isActive: 1
})

const mergedIntersections = computed(() => {
  const metrics = new Map(snapshot.intersections.map((item) => [item.id, item]))
  return intersections.value.map((item) => ({
    ...item,
    ...(metrics.get(item.id) || {})
  }))
})

const busiestIntersections = computed(() =>
  [...mergedIntersections.value].sort((left, right) => (right.currentVolume ?? 0) - (left.currentVolume ?? 0))
)

const activePlanCount = computed(() => plans.value.filter((item) => item.isActive === 1).length)
const activeIntersectionCount = computed(() => intersections.value.filter((item) => item.status !== 0).length)
const busyIntersectionCount = computed(() => mergedIntersections.value.filter((item) => (item.currentVolume ?? 0) >= 200).length)
const averageCycle = computed(() => {
  const cycles = mergedIntersections.value.map((item) => item.suggestedCycle).filter((item): item is number => Number.isFinite(item))
  if (!cycles.length) return 0
  return Math.round(cycles.reduce((sum, item) => sum + item, 0) / cycles.length)
})

onMounted(async () => {
  await Promise.all([loadIntersections(), loadPlans(), loadSnapshot()])
  timer = window.setInterval(() => {
    if (document.visibilityState === 'hidden') {
      return
    }
    void loadSnapshot()
  }, REFRESH_INTERVAL_MS)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})

async function loadIntersections() {
  const response = await getIntersectionsApi({ current: 1, size: 50, keyword: keyword.value })
  intersections.value = response.records
}

async function loadPlans() {
  plans.value = await getSignalPlansApi()
}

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

function openIntersectionCreate() {
  intersectionForm.id = undefined
  intersectionForm.name = ''
  intersectionForm.lng = 121.47
  intersectionForm.lat = 31.23
  intersectionForm.phaseCount = 4
  intersectionForm.status = 1
  intersectionDialog.value = true
}

function openIntersectionEdit(row: IntersectionRealtime) {
  intersectionForm.id = row.id
  intersectionForm.name = row.name
  intersectionForm.lng = Number(row.lng)
  intersectionForm.lat = Number(row.lat)
  intersectionForm.phaseCount = row.phaseCount
  intersectionForm.status = row.status ?? 1
  intersectionDialog.value = true
}

async function submitIntersection() {
  const payload: IntersectionPayload = {
    name: intersectionForm.name,
    lng: intersectionForm.lng,
    lat: intersectionForm.lat,
    phaseCount: intersectionForm.phaseCount,
    status: intersectionForm.status
  }
  if (intersectionForm.id) {
    await updateIntersectionApi(intersectionForm.id, payload)
  } else {
    await createIntersectionApi(payload)
  }
  intersectionDialog.value = false
  await Promise.all([loadIntersections(), loadSnapshot()])
}

async function handleDeleteIntersection(id: number) {
  await ElMessageBox.confirm('删除路口会影响方案绑定，是否继续？', '提示', { type: 'warning' })
  await deleteIntersectionApi(id)
  await Promise.all([loadIntersections(), loadPlans(), loadSnapshot()])
}

function openPlanCreate() {
  planForm.id = undefined
  planForm.intersectionId = intersections.value[0]?.id ?? 0
  planForm.planType = 'ADAPTIVE'
  planForm.phaseConfig = '{"phases":4}'
  planForm.cycleLength = 80
  planForm.greenRatio = 0.55
  planForm.isActive = 1
  planDialog.value = true
}

function openPlanEdit(row: SignalPlanRecord) {
  planForm.id = row.id
  planForm.intersectionId = row.intersectionId
  planForm.planType = row.planType
  planForm.phaseConfig = row.phaseConfig || ''
  planForm.cycleLength = row.cycleLength || 80
  planForm.greenRatio = row.greenRatio || 0.55
  planForm.isActive = row.isActive
  planDialog.value = true
}

async function submitPlan() {
  const payload: SignalPlanPayload = {
    intersectionId: planForm.intersectionId,
    planType: planForm.planType,
    phaseConfig: planForm.phaseConfig,
    cycleLength: planForm.cycleLength,
    greenRatio: planForm.greenRatio,
    isActive: planForm.isActive
  }
  if (planForm.id) {
    await updateSignalPlanApi(planForm.id, payload)
  } else {
    await createSignalPlanApi(payload)
  }
  planDialog.value = false
  await Promise.all([loadPlans(), loadSnapshot()])
}

async function handleDeletePlan(id: number) {
  await ElMessageBox.confirm('删除方案后将无法继续参与调度，是否继续？', '提示', { type: 'warning' })
  await deleteSignalPlanApi(id)
  await Promise.all([loadPlans(), loadSnapshot()])
}

function signalLampState(cycle?: number): 'RED' | 'YELLOW' | 'GREEN' {
  if (!cycle) return 'GREEN'
  if (cycle >= 110) return 'RED'
  if (cycle >= 85) return 'YELLOW'
  return 'GREEN'
}

function dispatchToneClass(cycle?: number) {
  if (!cycle) return 'dispatch-feed__item--calm'
  if (cycle >= 110) return 'dispatch-feed__item--critical'
  if (cycle >= 90) return 'dispatch-feed__item--watch'
  return 'dispatch-feed__item--calm'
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
</script>

<style scoped>
.signal-page {
  gap: 22px;
}

.ops-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(320px, 0.85fr);
  gap: 24px;
  padding: 28px;
  overflow: hidden;
  position: relative;
}

.ops-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at top left, rgba(99, 102, 241, 0.18), transparent 34%),
    radial-gradient(circle at bottom right, rgba(14, 165, 233, 0.14), transparent 28%);
  pointer-events: none;
}

.ops-hero > * {
  position: relative;
}

.ops-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(99, 102, 241, 0.12);
  color: var(--accent);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.ops-hero__copy h2 {
  margin: 16px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 40px;
  line-height: 0.96;
}

.ops-hero__copy p {
  margin: 0;
  max-width: 760px;
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.75;
}

.ops-hero__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.ops-hero__tags span {
  padding: 9px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(132, 146, 174, 0.14);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.ops-hero__summary {
  display: grid;
  gap: 12px;
  align-content: start;
}

.ops-hero__summary > div {
  padding: 18px 18px 16px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(132, 146, 174, 0.14);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.72);
}

.ops-hero__summary span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.ops-hero__summary strong {
  display: block;
  margin-top: 9px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 28px;
  line-height: 1;
}

.signal-page__stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.ops-strip {
  padding: 18px 20px;
}

.ops-strip__head {
  margin-bottom: 14px;
}

.ops-strip__head span {
  display: block;
  color: var(--text-secondary);
  font-size: 11px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.ops-strip__head strong {
  display: block;
  margin-top: 8px;
  font-size: 15px;
  line-height: 1.55;
}

.signal-page__stats :deep(.stat-tile) {
  padding: 14px 16px;
  border-radius: 20px;
  border: 1px solid rgba(132, 146, 174, 0.12);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(244, 247, 253, 0.9));
  box-shadow: none;
}

.signal-page__stats :deep(.stat-tile__label) {
  font-size: 11px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.signal-page__stats :deep(.stat-tile__value) {
  margin-top: 10px;
  font-size: 30px;
}

.signal-page__stats :deep(.stat-tile__foot) {
  margin-top: 10px;
}

.signal-stage {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(340px, 0.9fr);
  gap: 20px;
  align-items: start;
}

.signal-stage__map {
  align-self: stretch;
}

.signal-stage__side {
  display: grid;
  gap: 20px;
}

.focus-list,
.dispatch-feed {
  display: grid;
  gap: 14px;
}

.focus-card {
  padding: 18px;
  border-radius: 20px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(246, 248, 252, 0.92));
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.focus-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.focus-card__head strong {
  display: block;
  font-size: 16px;
}

.focus-card__head p {
  margin: 6px 0 0;
  color: var(--text-secondary);
  font-size: 12px;
}

.focus-card__metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 16px;
}

.focus-card__metrics div {
  padding: 12px;
  border-radius: 16px;
  background: white;
  border: 1px solid rgba(132, 146, 174, 0.1);
}

.focus-card__metrics span {
  display: block;
  color: var(--text-secondary);
  font-size: 11px;
}

.focus-card__metrics strong {
  display: block;
  margin-top: 7px;
  font-size: 15px;
}

.dispatch-feed__item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
  border-radius: 18px;
  border: 1px solid transparent;
}

.dispatch-feed__item strong {
  display: block;
  font-size: 15px;
}

.dispatch-feed__item p {
  margin: 7px 0 0;
  font-size: 13px;
  line-height: 1.6;
}

.dispatch-feed__item time {
  font-size: 12px;
  white-space: nowrap;
}

.dispatch-feed__item--critical {
  background: linear-gradient(135deg, rgba(255, 244, 244, 0.98), rgba(254, 226, 226, 0.88));
  border-color: rgba(248, 113, 113, 0.3);
}

.dispatch-feed__item--critical strong,
.dispatch-feed__item--critical time {
  color: #991b1b;
}

.dispatch-feed__item--critical p {
  color: #7f1d1d;
}

.dispatch-feed__item--watch {
  background: linear-gradient(135deg, rgba(255, 249, 235, 0.98), rgba(254, 240, 199, 0.92));
  border-color: rgba(245, 158, 11, 0.24);
}

.dispatch-feed__item--watch strong,
.dispatch-feed__item--watch time {
  color: #9a3412;
}

.dispatch-feed__item--watch p {
  color: #92400e;
}

.dispatch-feed__item--calm {
  background: linear-gradient(135deg, rgba(240, 253, 250, 0.96), rgba(209, 250, 229, 0.9));
  border-color: rgba(16, 185, 129, 0.2);
}

.dispatch-feed__item--calm strong,
.dispatch-feed__item--calm time {
  color: #065f46;
}

.dispatch-feed__item--calm p {
  color: #047857;
}

.workspace-tabs :deep(.el-tabs__header) {
  margin-bottom: 22px;
}

.workspace-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.workspace-tabs :deep(.el-tabs__item) {
  height: 40px;
  padding: 0 18px;
  font-weight: 700;
}

@media (max-width: 1400px) {
  .signal-stage,
  .ops-hero {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 960px) {
  .signal-page__stats,
  .focus-card__metrics {
    grid-template-columns: 1fr;
  }

  .ops-hero {
    padding: 22px;
  }

  .ops-hero__copy h2 {
    font-size: 34px;
  }
}
</style>
