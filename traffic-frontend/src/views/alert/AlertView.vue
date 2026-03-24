<template>
  <div class="page-shell alert-page">
    <section class="ops-hero panel-card">
      <div class="ops-hero__copy">
        <span class="ops-hero__eyebrow">事件联动</span>
        <h2>告警处置中心</h2>
        <p>统一查看预警态势、待处置事件与联动路径，支持从事件识别到现场响应的快速闭环处置。</p>
        <div class="ops-hero__tags">
          <span>{{ pendingAlerts.length }} 条待处置事件</span>
          <span>{{ highPriorityAlertCount }} 条高等级事件</span>
          <span>{{ activeRuleCount }} 条规则生效中</span>
        </div>
      </div>

      <div class="ops-hero__summary">
        <div>
          <span>当前重点事件</span>
          <strong>{{ selectedAlert?.level ?? pendingAlerts[0]?.level ?? 'NORMAL' }}</strong>
          <p>{{ selectedAlert?.content ?? pendingAlerts[0]?.content ?? '暂无待处置事件' }}</p>
        </div>
        <div>
          <span>联动车辆</span>
          <strong>{{ selectedBus?.plateNo ?? '待选择' }}</strong>
          <p>{{ selectedBus?.lineName ?? '请选择具备定位信息的车辆' }}</p>
        </div>
        <div>
          <span>目标路口</span>
          <strong>{{ selectedIntersection?.name ?? '待选择' }}</strong>
          <p>系统可根据事件位置自动匹配就近路口</p>
        </div>
      </div>
    </section>

    <section class="ops-strip panel-card">
      <div class="ops-strip__head">
        <div>
          <span>运行指针</span>
          <strong>把事件压力、规则状态和联动车辆压成一条处置带，先判断是否需要应急演示。</strong>
        </div>
      </div>
      <div class="alert-page__stats">
        <StatTile label="待处置事件" :value="pendingAlerts.length" helper="当前状态为待处理的事件数" tone="primary" />
        <StatTile label="高等级事件" :value="highPriorityAlertCount" helper="优先关注 HIGH 等级事件" tone="sky" />
        <StatTile label="生效规则" :value="activeRuleCount" helper="当前启用的预警规则数量" tone="emerald" />
        <StatTile label="可调度车辆" :value="routedBuses.length" helper="具备实时定位信息的车辆数量" tone="primary" />
      </div>
    </section>

    <div class="alert-stage">
      <AMapContainer
        class="alert-stage__map"
        :intersections="snapshot.intersections"
        :buses="snapshot.buses"
        :priority-route="priorityRoute"
        title="事件联动地图"
        subtitle="支持大屏查看，重点观察事件位置、联动车辆和优先通行路径。"
        :min-height="580"
        @route-resolved="handleRouteResolved"
      />

      <div class="alert-stage__side">
        <PanelCard title="联动处置" description="选择事件、车辆与目标路口，快速生成优先通行路径">
          <div class="route-form">
            <div class="workbench-focus">
              <article>
                <span>事件锚点</span>
                <strong>{{ selectedAlert?.level ?? '待选择' }}</strong>
                <p>{{ selectedAlert?.location || '优先从待处置事件列表中选择目标。' }}</p>
              </article>
              <article>
                <span>联动车辆</span>
                <strong>{{ selectedBus?.plateNo ?? '待选择' }}</strong>
                <p>{{ selectedBus?.lineName || '请选择具备定位能力的车辆。' }}</p>
              </article>
              <article>
                <span>目标路口</span>
                <strong>{{ selectedIntersection?.name ?? '待选择' }}</strong>
                <p>系统支持按事件位置自动匹配就近路口。</p>
              </article>
            </div>

            <el-form label-position="top">
              <el-form-item label="待处置事件">
                <el-select v-model="selectedAlertId" clearable placeholder="选择待处置事件">
                  <el-option
                    v-for="item in pendingAlerts"
                    :key="item.id"
                    :label="`${item.level} · ${item.content}`"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="联动车辆">
                <el-select v-model="selectedBusId" placeholder="选择联动车辆">
                  <el-option
                    v-for="item in routedBuses"
                    :key="item.id"
                    :label="`${item.plateNo} · ${item.lineName}`"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="目标路口">
                <el-select v-model="selectedIntersectionId" placeholder="选择目标路口">
                  <el-option v-for="item in snapshot.intersections" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-form>

            <div class="route-actions">
              <el-button @click="autoAssignRoute">自动匹配</el-button>
              <el-button type="primary" @click="focusFirstPending">定位首条待处置事件</el-button>
            </div>

            <div class="route-metrics">
              <article>
                <span>起点车辆</span>
                <strong>{{ selectedBus?.plateNo ?? '未选择' }}</strong>
              </article>
              <article>
                <span>目标路口</span>
                <strong>{{ selectedIntersection?.name ?? '未选择' }}</strong>
              </article>
              <article>
                <span>路线里程</span>
                <strong>{{ routeDistance }}</strong>
              </article>
              <article>
                <span>预估耗时</span>
                <strong>{{ routeDuration }}</strong>
              </article>
            </div>

            <p class="route-note">
              {{ selectedAlert?.content || '选择待处置事件后，系统会自动尝试匹配目标路口并绘制优先通行路径。' }}
            </p>
          </div>
        </PanelCard>

        <PanelCard title="待处置事件" description="优先关注高等级和未处理事件，支持一键聚焦当前事件">
          <div class="pending-feed">
            <article
              v-for="item in pendingAlerts.slice(0, 5)"
              :key="item.id"
              class="pending-feed__item"
              :class="alertToneClass(item.level)"
              @click="selectAlert(item)"
            >
              <div>
                <strong>{{ item.level }} · {{ item.location || '系统识别' }}</strong>
                <p>{{ item.content }}</p>
              </div>
              <time>{{ formatDate(item.createdAt) }}</time>
            </article>
            <p v-if="!pendingAlerts.length" class="pending-feed__empty">当前没有待处置事件，系统运行平稳。</p>
          </div>
        </PanelCard>
      </div>
    </div>

    <PanelCard title="告警治理" description="统一查看事件记录与规则配置，保障处置流程与规则策略清晰可追踪">
      <el-tabs v-model="workspaceTab" class="workspace-tabs">
        <el-tab-pane label="事件记录" name="records">
          <div class="table-toolbar">
            <div class="table-toolbar__actions">
              <el-button @click="loadRecords">刷新</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button @click="focusFirstPending">聚焦首条待处置事件</el-button>
            </div>
          </div>

          <el-table :data="records.records">
            <el-table-column prop="level" label="等级" width="100" />
            <el-table-column prop="content" label="事件内容" min-width="260" show-overflow-tooltip />
            <el-table-column prop="location" label="位置" min-width="160" />
            <el-table-column prop="status" label="状态" width="120" />
            <el-table-column prop="createdAt" label="创建时间" min-width="160" />
            <el-table-column prop="handledAt" label="处置时间" min-width="160" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="handleRecord(row.id)" :disabled="row.status === 'HANDLED'">
                  {{ row.status === 'HANDLED' ? '已处理' : '标记已处理' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="规则治理" name="rules">
          <div class="table-toolbar">
            <div class="table-toolbar__actions">
              <el-button @click="loadRules">刷新</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button type="primary" @click="openRuleCreate">新增规则</el-button>
            </div>
          </div>

          <el-table :data="rules.records">
            <el-table-column prop="name" label="规则名称" min-width="160" />
            <el-table-column prop="type" label="类型" width="150" />
            <el-table-column prop="conditionJson" label="触发条件" min-width="180" show-overflow-tooltip />
            <el-table-column prop="level" label="等级" width="100" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="status-pill" :class="row.enabled === 1 ? 'status-pill--active' : 'status-pill--inactive'">
                  {{ row.enabled === 1 ? '启用' : '停用' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button link type="primary" @click="openRuleEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteRule(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </PanelCard>

    <el-dialog v-model="ruleDialog" :title="ruleForm.id ? '编辑规则' : '新增规则'" width="560px">
      <el-form label-position="top">
        <el-form-item label="规则名称"><el-input v-model="ruleForm.name" /></el-form-item>
        <el-form-item label="规则类型">
          <el-select v-model="ruleForm.type">
            <el-option label="LOW_SPEED" value="LOW_SPEED" />
            <el-option label="HIGH_VOLUME" value="HIGH_VOLUME" />
            <el-option label="HIGH_OCCUPANCY" value="HIGH_OCCUPANCY" />
          </el-select>
        </el-form-item>
        <el-form-item label="阈值 JSON"><el-input v-model="ruleForm.conditionJson" /></el-form-item>
        <el-form-item label="等级">
          <el-select v-model="ruleForm.level">
            <el-option label="LOW" value="LOW" />
            <el-option label="MEDIUM" value="MEDIUM" />
            <el-option label="HIGH" value="HIGH" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="ruleForm.enabled">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialog = false">取消</el-button>
        <el-button type="primary" @click="submitRule">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'

import {
  createAlertRuleApi,
  deleteAlertRuleApi,
  getAlertRecordsApi,
  getAlertRulesApi,
  getDashboardSnapshotApi,
  handleAlertRecordApi,
  updateAlertRuleApi,
  type AlertRecord,
  type AlertRulePayload,
  type AlertRuleRecord,
  type BusRealtime,
  type DashboardSnapshot,
  type IntersectionRealtime
} from '@/api/business'
import type { PageResponse } from '@/api/system'
import AMapContainer from '@/components/AMapContainer.vue'
import PanelCard from '@/components/PanelCard.vue'
import StatTile from '@/components/StatTile.vue'

const rules = reactive<PageResponse<AlertRuleRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 20
})
const records = reactive<PageResponse<AlertRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 20
})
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
const ruleDialog = ref(false)
const workspaceTab = ref('records')
const selectedAlertId = ref<number>()
const selectedBusId = ref<number>()
const selectedIntersectionId = ref<number>()
const routeState = reactive({
  distance: 0,
  duration: 0
})
let timer: number | undefined
let boardRefreshing = false
const REFRESH_INTERVAL_MS = 10000

const ruleForm = reactive<AlertRulePayload & { id?: number }>({
  name: '',
  type: 'LOW_SPEED',
  conditionJson: '{"threshold": 20}',
  level: 'HIGH',
  enabled: 1
})

const pendingAlerts = computed(() => records.records.filter((item) => item.status === 'PENDING'))
const routedBuses = computed(() => snapshot.buses.filter((item) => item.lng && item.lat))
const activeRuleCount = computed(() => rules.records.filter((item) => item.enabled === 1).length)
const highPriorityAlertCount = computed(() =>
  records.records.filter((item) => item.status === 'PENDING' && ['HIGH', '严重', 'SEVERE'].includes(item.level)).length
)
const selectedAlert = computed(() => pendingAlerts.value.find((item) => item.id === selectedAlertId.value))
const selectedBus = computed(() => routedBuses.value.find((item) => item.id === selectedBusId.value))
const selectedIntersection = computed(() =>
  snapshot.intersections.find((item) => item.id === selectedIntersectionId.value)
)

const priorityRoute = computed(() => {
  if (!selectedBus.value?.lng || !selectedBus.value?.lat || !selectedIntersection.value) {
    return null
  }
  return {
    start: {
      lng: Number(selectedBus.value.lng),
      lat: Number(selectedBus.value.lat),
      label: selectedBus.value.plateNo
    },
    end: {
      lng: Number(selectedIntersection.value.lng),
      lat: Number(selectedIntersection.value.lat),
      label: selectedIntersection.value.name
    },
    label: selectedAlert.value ? `应急优先路径 · ${selectedAlert.value.level}` : '应急优先路径'
  }
})

const routeDistance = computed(() => (routeState.distance ? `${(routeState.distance / 1000).toFixed(2)} km` : '--'))
const routeDuration = computed(() => (routeState.duration ? `${Math.round(routeState.duration / 60)} 分钟` : '--'))

onMounted(async () => {
  await Promise.all([loadRules(), loadRecords(), loadSnapshot()])
  autoAssignRoute()
  timer = window.setInterval(() => {
    if (document.visibilityState === 'hidden') {
      return
    }
    void refreshAlertBoard()
  }, REFRESH_INTERVAL_MS)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})

watch(
  () => pendingAlerts.value,
  () => {
    if (!selectedAlertId.value && pendingAlerts.value.length) {
      selectedAlertId.value = pendingAlerts.value[0].id
    }
  },
  { deep: true }
)

watch(
  () => routedBuses.value,
  () => {
    if (!selectedBusId.value && routedBuses.value.length) {
      selectedBusId.value = routedBuses.value[0].id
    }
  },
  { deep: true }
)

watch(selectedAlertId, () => {
  if (!selectedAlert.value) return
  const matched = guessIntersectionByLocation(selectedAlert.value.location)
  if (matched) {
    selectedIntersectionId.value = matched.id
  }
})

async function loadRules() {
  Object.assign(rules, await getAlertRulesApi({ current: 1, size: 50 }))
}

async function loadRecords() {
  Object.assign(records, await getAlertRecordsApi({ current: 1, size: 50 }))
}

async function loadSnapshot() {
  Object.assign(snapshot, await getDashboardSnapshotApi())
}

async function refreshAlertBoard() {
  if (boardRefreshing) {
    return
  }
  boardRefreshing = true
  try {
    await Promise.all([loadSnapshot(), loadRecords()])
  } finally {
    boardRefreshing = false
  }
}

function openRuleCreate() {
  ruleForm.id = undefined
  ruleForm.name = ''
  ruleForm.type = 'LOW_SPEED'
  ruleForm.conditionJson = '{"threshold": 20}'
  ruleForm.level = 'HIGH'
  ruleForm.enabled = 1
  ruleDialog.value = true
}

function openRuleEdit(row: AlertRuleRecord) {
  ruleForm.id = row.id
  ruleForm.name = row.name
  ruleForm.type = row.type
  ruleForm.conditionJson = row.conditionJson || ''
  ruleForm.level = row.level
  ruleForm.enabled = row.enabled
  ruleDialog.value = true
}

async function submitRule() {
  const payload: AlertRulePayload = {
    name: ruleForm.name,
    type: ruleForm.type,
    conditionJson: ruleForm.conditionJson,
    level: ruleForm.level,
    enabled: ruleForm.enabled
  }
  if (ruleForm.id) {
    await updateAlertRuleApi(ruleForm.id, payload)
  } else {
    await createAlertRuleApi(payload)
  }
  ruleDialog.value = false
  await loadRules()
}

async function handleDeleteRule(id: number) {
  await ElMessageBox.confirm('删除规则不会影响历史事件，但会停止新的规则触发，是否继续？', '风险提示', {
    type: 'warning'
  })
  await deleteAlertRuleApi(id)
  await loadRules()
}

async function handleRecord(id: number) {
  await handleAlertRecordApi(id, 'HANDLED')
  await Promise.all([loadRecords(), loadSnapshot()])
  focusFirstPending()
}

function focusFirstPending() {
  if (pendingAlerts.value[0]) {
    selectedAlertId.value = pendingAlerts.value[0].id
  }
  if (routedBuses.value[0]) {
    selectedBusId.value = routedBuses.value[0].id
  }
  const matched = guessIntersectionByLocation(pendingAlerts.value[0]?.location)
  selectedIntersectionId.value = matched?.id ?? snapshot.intersections[0]?.id
}

function autoAssignRoute() {
  if (!selectedAlertId.value && pendingAlerts.value[0]) {
    selectedAlertId.value = pendingAlerts.value[0].id
  }
  if (!selectedBusId.value && routedBuses.value[0]) {
    selectedBusId.value = routedBuses.value[0].id
  }
  if (!selectedIntersectionId.value) {
    const matched = guessIntersectionByLocation(selectedAlert.value?.location)
    selectedIntersectionId.value = matched?.id ?? snapshot.intersections[0]?.id
  }
}

function selectAlert(item: AlertRecord) {
  selectedAlertId.value = item.id
  const matched = guessIntersectionByLocation(item.location)
  selectedIntersectionId.value = matched?.id ?? snapshot.intersections[0]?.id
  selectedBusId.value = selectedBusId.value ?? routedBuses.value[0]?.id
}

function guessIntersectionByLocation(location?: string) {
  if (!location) {
    return snapshot.intersections[0]
  }
  return snapshot.intersections.find(
    (item) => item.name.includes(location) || location.includes(item.name) || item.name.split('-')[0]?.includes(location)
  )
}

function handleRouteResolved(payload: { distance: number; duration: number }) {
  routeState.distance = payload.distance
  routeState.duration = payload.duration
}

function alertToneClass(level?: string) {
  if (['HIGH', 'SEVERE', '严重'].includes(level || '')) return 'pending-feed__item--critical'
  if (['MEDIUM', '中'].includes(level || '')) return 'pending-feed__item--watch'
  return 'pending-feed__item--calm'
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
.alert-page {
  gap: 22px;
}

.ops-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(320px, 0.95fr);
  gap: 24px;
  padding: 28px;
  position: relative;
  overflow: hidden;
}

.ops-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at top left, rgba(248, 113, 113, 0.18), transparent 34%),
    radial-gradient(circle at bottom right, rgba(245, 158, 11, 0.14), transparent 30%);
  pointer-events: none;
}

.ops-hero > * {
  position: relative;
}

.ops-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(248, 113, 113, 0.12);
  color: #b91c1c;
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

.ops-hero__summary p {
  margin: 8px 0 0;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.6;
}

.alert-page__stats {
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

.alert-page__stats :deep(.stat-tile) {
  padding: 14px 16px;
  border-radius: 20px;
  border: 1px solid rgba(132, 146, 174, 0.12);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(254, 248, 244, 0.92));
  box-shadow: none;
}

.alert-page__stats :deep(.stat-tile__label) {
  font-size: 11px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.alert-page__stats :deep(.stat-tile__value) {
  margin-top: 10px;
  font-size: 30px;
}

.alert-page__stats :deep(.stat-tile__foot) {
  margin-top: 10px;
}

.alert-stage {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(360px, 0.9fr);
  gap: 20px;
  align-items: start;
}

.alert-stage__side {
  display: grid;
  gap: 20px;
}

.route-form {
  display: grid;
  gap: 18px;
}

.workbench-focus {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.workbench-focus article {
  padding: 14px 16px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(246, 248, 252, 0.92));
  border: 1px solid rgba(132, 146, 174, 0.12);
}

.workbench-focus span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.workbench-focus strong {
  display: block;
  margin-top: 8px;
  font-size: 16px;
}

.workbench-focus p {
  margin: 8px 0 0;
  color: var(--text-secondary);
  font-size: 12px;
  line-height: 1.6;
}

.route-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.route-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.route-metrics article {
  padding: 14px 16px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(246, 248, 252, 0.92));
  border: 1px solid rgba(132, 146, 174, 0.12);
}

.route-metrics span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.route-metrics strong {
  display: block;
  margin-top: 8px;
  font-size: 18px;
}

.route-note {
  margin: 0;
  color: var(--text-secondary);
  line-height: 1.7;
}

.pending-feed {
  display: grid;
  gap: 14px;
}

.pending-feed__item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 16px 18px;
  border-radius: 18px;
  border: 1px solid transparent;
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.pending-feed__item:hover {
  transform: translateY(-1px);
  box-shadow: 0 16px 32px rgba(15, 23, 42, 0.08);
}

.pending-feed__item strong {
  display: block;
  font-size: 15px;
}

.pending-feed__item p {
  margin: 7px 0 0;
  font-size: 13px;
  line-height: 1.6;
}

.pending-feed__item time {
  white-space: nowrap;
  font-size: 12px;
}

.pending-feed__item--critical {
  background: linear-gradient(135deg, rgba(255, 244, 244, 0.98), rgba(254, 226, 226, 0.88));
  border-color: rgba(248, 113, 113, 0.3);
}

.pending-feed__item--critical strong,
.pending-feed__item--critical time {
  color: #991b1b;
}

.pending-feed__item--critical p {
  color: #7f1d1d;
}

.pending-feed__item--watch {
  background: linear-gradient(135deg, rgba(255, 249, 235, 0.98), rgba(254, 240, 199, 0.92));
  border-color: rgba(245, 158, 11, 0.24);
}

.pending-feed__item--watch strong,
.pending-feed__item--watch time {
  color: #9a3412;
}

.pending-feed__item--watch p {
  color: #92400e;
}

.pending-feed__item--calm {
  background: linear-gradient(135deg, rgba(240, 253, 250, 0.96), rgba(209, 250, 229, 0.9));
  border-color: rgba(16, 185, 129, 0.2);
}

.pending-feed__item--calm strong,
.pending-feed__item--calm time {
  color: #065f46;
}

.pending-feed__item--calm p {
  color: #047857;
}

.pending-feed__empty {
  margin: 0;
  padding: 16px 18px;
  border-radius: 18px;
  background: var(--surface-muted);
  color: var(--text-secondary);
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

@media (max-width: 1280px) {
  .alert-page__stats,
  .alert-stage,
  .ops-hero {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .workbench-focus,
  .route-metrics {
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
