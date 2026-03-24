<template>
  <div class="page-shell transit-page">
    <section class="ops-hero panel-card">
      <div class="ops-hero__copy">
        <span class="ops-hero__eyebrow">公交协同</span>
        <h2>公交调度中心</h2>
        <p>
          统一查看车辆分布、线路节奏和调度记录，便于识别低速路段、车辆堆积和班次异常。
        </p>
        <div class="ops-hero__tags">
          <span>{{ activeLineCount }} 条线路运行中</span>
          <span>{{ onlineVehicleCount }} 辆车辆在线</span>
          <span>{{ dispatches.length }} 条调度建议待查看</span>
        </div>
      </div>

      <div class="ops-hero__summary">
        <div>
          <span>当前重点线路</span>
          <strong>{{ routeCards[0]?.headline ?? '暂无重点线路' }}</strong>
        </div>
        <div>
          <span>车队均速</span>
          <strong>{{ averageVehicleSpeed }} km/h</strong>
        </div>
        <div>
          <span>最新调度时间</span>
          <strong>{{ formatDate(dispatches[0]?.createdAt) }}</strong>
        </div>
      </div>
    </section>

    <section class="ops-strip panel-card">
      <div class="ops-strip__head">
        <div>
          <span>运行指针</span>
          <strong>把线路密度、在线车队、速度和调度压力压成一条更紧凑的运营带。</strong>
        </div>
      </div>
      <div class="transit-page__stats">
        <StatTile label="运行线路" :value="activeLineCount" helper="当前启用的公交线路数量" tone="primary" />
        <StatTile label="在线车辆" :value="onlineVehicleCount" helper="根据实时状态合并后的在线车辆" tone="sky" />
        <StatTile label="车队均速" :value="`${averageVehicleSpeed} km/h`" helper="优先发现低速和堆积路段" tone="emerald" />
        <StatTile label="调度建议" :value="dispatches.length" helper="来自拥堵与运行态势的建议条数" tone="primary" />
      </div>
    </section>

    <div class="transit-stage">
      <AMapContainer
        class="transit-stage__map"
        :intersections="snapshot.intersections"
        :buses="snapshot.buses"
        title="车辆运行态势图"
        subtitle="支持大屏查看，优先关注车辆分布、线路密度和调度变化。"
        :min-height="580"
      />

      <div class="transit-stage__side">
        <PanelCard title="线路节奏" description="直观查看线路里程、站点规模和车辆分配状态">
          <div class="route-list">
            <article v-for="card in routeCards.slice(0, 4)" :key="card.id" class="route-card">
              <div class="route-card__head">
                <div>
                  <strong>{{ card.headline }}</strong>
                  <p>{{ card.subline }}</p>
                </div>
                <span>{{ card.vehicleCount }} 车</span>
              </div>

              <div class="route-card__metrics">
                <div>
                  <span>里程</span>
                  <strong>{{ card.lengthText }}</strong>
                </div>
                <div>
                  <span>站点</span>
                  <strong>{{ card.stationCount }}</strong>
                </div>
                <div>
                  <span>状态</span>
                  <strong>{{ card.statusText }}</strong>
                </div>
              </div>
            </article>
          </div>
        </PanelCard>

        <PanelCard title="公交运行记录" description="高亮展示普通、关注和紧急调度动作，便于快速响应">
          <div class="dispatch-feed">
            <article
              v-for="item in dispatches.slice(0, 6)"
              :key="item.id"
              class="dispatch-feed__item"
              :class="dispatchToneClass(item.action)"
            >
              <div>
                <strong>{{ item.action || '维持班次' }}</strong>
                <p>{{ item.detail || '暂无补充说明' }}</p>
              </div>
              <time>{{ formatDate(item.createdAt) }}</time>
            </article>
          </div>
        </PanelCard>
      </div>
    </div>

    <PanelCard title="运维工作台" description="集中维护线路和车辆资料，保持主视图聚焦运行判断">
      <el-tabs v-model="workspaceTab" class="workspace-tabs">
        <el-tab-pane label="线路维护" name="lines">
          <div class="table-toolbar">
            <div class="table-toolbar__actions">
              <el-button @click="loadLines">刷新</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button type="primary" @click="openLineCreate">新增线路</el-button>
            </div>
          </div>

          <el-table :data="lines.records">
            <el-table-column prop="lineNo" label="线路编号" width="120" />
            <el-table-column prop="name" label="线路名称" min-width="180" />
            <el-table-column prop="stations" label="站点" min-width="240" show-overflow-tooltip />
            <el-table-column prop="totalLength" label="里程(km)" width="110" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openLineEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteLine(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="车辆维护" name="vehicles">
          <div class="table-toolbar">
            <div class="table-toolbar__actions">
              <el-button @click="loadVehicles">刷新</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button type="primary" @click="openVehicleCreate">新增车辆</el-button>
            </div>
          </div>

          <el-table :data="mergedVehicles">
            <el-table-column prop="plateNo" label="车牌号" min-width="140" />
            <el-table-column prop="lineId" label="线路 ID" width="90" />
            <el-table-column prop="status" label="状态" width="120" />
            <el-table-column prop="speed" label="速度" width="100" />
            <el-table-column prop="lastReportTime" label="最近上报" min-width="170" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openVehicleEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteVehicle(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </PanelCard>

    <el-dialog v-model="lineDialog" :title="lineForm.id ? '编辑线路' : '新增线路'" width="560px">
      <el-form label-position="top">
        <el-form-item label="线路编号"><el-input v-model="lineForm.lineNo" /></el-form-item>
        <el-form-item label="线路名称"><el-input v-model="lineForm.name" /></el-form-item>
        <el-form-item label="站点"><el-input v-model="lineForm.stations" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="总里程"><el-input-number v-model="lineForm.totalLength" :min="1" :step="0.5" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="lineForm.status">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lineDialog = false">取消</el-button>
        <el-button type="primary" @click="submitLine">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="vehicleDialog" :title="vehicleForm.id ? '编辑车辆' : '新增车辆'" width="560px">
      <el-form label-position="top">
        <el-form-item label="车牌号"><el-input v-model="vehicleForm.plateNo" /></el-form-item>
        <el-form-item label="所属线路">
          <el-select v-model="vehicleForm.lineId">
            <el-option v-for="item in lines.records" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="vehicleForm.status">
            <el-option label="ONLINE" value="ONLINE" />
            <el-option label="OFFLINE" value="OFFLINE" />
            <el-option label="MAINTAIN" value="MAINTAIN" />
          </el-select>
        </el-form-item>
        <el-form-item label="经度"><el-input-number v-model="vehicleForm.lng" :precision="6" :step="0.0001" /></el-form-item>
        <el-form-item label="纬度"><el-input-number v-model="vehicleForm.lat" :precision="6" :step="0.0001" /></el-form-item>
        <el-form-item label="速度"><el-input-number v-model="vehicleForm.speed" :min="0" :step="1" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="vehicleDialog = false">取消</el-button>
        <el-button type="primary" @click="submitVehicle">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

import {
  createBusLineApi,
  createBusVehicleApi,
  deleteBusLineApi,
  deleteBusVehicleApi,
  getBusDispatchesApi,
  getBusLinesApi,
  getBusVehiclesApi,
  getDashboardSnapshotApi,
  updateBusLineApi,
  updateBusVehicleApi,
  type BusLinePayload,
  type BusLineRecord,
  type BusVehiclePayload,
  type BusVehicleRecord,
  type DashboardSnapshot,
  type DispatchRecord
} from '@/api/business'
import type { PageResponse } from '@/api/system'
import AMapContainer from '@/components/AMapContainer.vue'
import PanelCard from '@/components/PanelCard.vue'
import StatTile from '@/components/StatTile.vue'

const lines = reactive<PageResponse<BusLineRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 20
})
const vehicles = reactive<PageResponse<BusVehicleRecord>>({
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
const dispatches = ref<DispatchRecord[]>([])
const workspaceTab = ref('lines')
const lineDialog = ref(false)
const vehicleDialog = ref(false)
let timer: number | undefined
let snapshotLoading = false
const REFRESH_INTERVAL_MS = 10000

const lineForm = reactive<BusLinePayload & { id?: number }>({
  lineNo: '',
  name: '',
  stations: '',
  totalLength: 10,
  status: 1
})

const vehicleForm = reactive<BusVehiclePayload & { id?: number }>({
  plateNo: '',
  lineId: 0,
  status: 'ONLINE',
  lng: 121.47,
  lat: 31.23,
  speed: 20
})

const mergedVehicles = computed(() => {
  const realtime = new Map(snapshot.buses.map((item) => [item.plateNo, item]))
  return vehicles.records.map((item) => ({
    ...item,
    ...(realtime.get(item.plateNo) || {})
  }))
})

const activeLineCount = computed(() => lines.records.filter((item) => item.status !== 0).length)
const onlineVehicleCount = computed(() => mergedVehicles.value.filter((item) => item.status === 'ONLINE').length)
const averageVehicleSpeed = computed(() => {
  const speeds = mergedVehicles.value.map((item) => item.speed).filter((item): item is number => Number.isFinite(item))
  if (!speeds.length) return 0
  return Math.round(speeds.reduce((sum, item) => sum + item, 0) / speeds.length)
})

const routeCards = computed(() =>
  lines.records.map((item) => {
    const vehicleCount = mergedVehicles.value.filter((vehicle) => vehicle.lineId === item.id).length
    return {
      id: item.id,
      headline: `${item.lineNo} · ${item.name}`,
      subline: vehicleCount ? `已分配 ${vehicleCount} 辆车` : '当前没有车辆挂载',
      vehicleCount,
      lengthText: `${item.totalLength ?? 0} km`,
      stationCount: countStations(item.stations),
      statusText: item.status === 1 ? '启用' : '停用'
    }
  })
)

onMounted(async () => {
  await Promise.all([loadLines(), loadVehicles(), loadDispatches(), loadSnapshot()])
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

async function loadLines() {
  Object.assign(lines, await getBusLinesApi({ current: 1, size: 50 }))
}

async function loadVehicles() {
  Object.assign(vehicles, await getBusVehiclesApi({ current: 1, size: 50 }))
}

async function loadDispatches() {
  dispatches.value = await getBusDispatchesApi()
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

function openLineCreate() {
  lineForm.id = undefined
  lineForm.lineNo = ''
  lineForm.name = ''
  lineForm.stations = ''
  lineForm.totalLength = 10
  lineForm.status = 1
  lineDialog.value = true
}

function openLineEdit(row: BusLineRecord) {
  lineForm.id = row.id
  lineForm.lineNo = row.lineNo
  lineForm.name = row.name
  lineForm.stations = row.stations || ''
  lineForm.totalLength = row.totalLength || 10
  lineForm.status = row.status
  lineDialog.value = true
}

async function submitLine() {
  const payload: BusLinePayload = {
    lineNo: lineForm.lineNo,
    name: lineForm.name,
    stations: lineForm.stations,
    totalLength: lineForm.totalLength,
    status: lineForm.status
  }
  if (lineForm.id) {
    await updateBusLineApi(lineForm.id, payload)
  } else {
    await createBusLineApi(payload)
  }
  lineDialog.value = false
  await loadLines()
}

async function handleDeleteLine(id: number) {
  await ElMessageBox.confirm('删除线路前请确认关联车辆已处理。', '提示', { type: 'warning' })
  await deleteBusLineApi(id)
  await loadLines()
}

function openVehicleCreate() {
  vehicleForm.id = undefined
  vehicleForm.plateNo = ''
  vehicleForm.lineId = lines.records[0]?.id ?? 0
  vehicleForm.status = 'ONLINE'
  vehicleForm.lng = 121.47
  vehicleForm.lat = 31.23
  vehicleForm.speed = 20
  vehicleDialog.value = true
}

function openVehicleEdit(row: BusVehicleRecord) {
  vehicleForm.id = row.id
  vehicleForm.plateNo = row.plateNo
  vehicleForm.lineId = row.lineId
  vehicleForm.status = row.status
  vehicleForm.lng = row.lng || 121.47
  vehicleForm.lat = row.lat || 31.23
  vehicleForm.speed = row.speed || 20
  vehicleDialog.value = true
}

async function submitVehicle() {
  const payload: BusVehiclePayload = {
    plateNo: vehicleForm.plateNo,
    lineId: vehicleForm.lineId,
    status: vehicleForm.status,
    lng: vehicleForm.lng,
    lat: vehicleForm.lat,
    speed: vehicleForm.speed
  }
  if (vehicleForm.id) {
    await updateBusVehicleApi(vehicleForm.id, payload)
  } else {
    await createBusVehicleApi(payload)
  }
  vehicleDialog.value = false
  await Promise.all([loadVehicles(), loadSnapshot()])
}

async function handleDeleteVehicle(id: number) {
  await ElMessageBox.confirm('删除车辆后将丢失该车辆的实时定位。', '提示', { type: 'warning' })
  await deleteBusVehicleApi(id)
  await Promise.all([loadVehicles(), loadSnapshot()])
}

function countStations(value?: string) {
  if (!value) return 0
  return value
    .split(/[,\n，；;|/]+/)
    .map((item) => item.trim())
    .filter(Boolean).length
}

function dispatchToneClass(action?: string) {
  if (!action) return 'dispatch-feed__item--calm'
  if (/加密|改道|优先|应急/i.test(action)) return 'dispatch-feed__item--critical'
  if (/调整|提醒|补班/i.test(action)) return 'dispatch-feed__item--watch'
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
.transit-page {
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
    radial-gradient(circle at top left, rgba(14, 165, 233, 0.16), transparent 35%),
    radial-gradient(circle at bottom right, rgba(16, 185, 129, 0.14), transparent 28%);
  pointer-events: none;
}

.ops-hero > * {
  position: relative;
}

.ops-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.12);
  color: #0284c7;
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

.transit-page__stats {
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

.transit-page__stats :deep(.stat-tile) {
  padding: 14px 16px;
  border-radius: 20px;
  border: 1px solid rgba(132, 146, 174, 0.12);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(243, 249, 249, 0.92));
  box-shadow: none;
}

.transit-page__stats :deep(.stat-tile__label) {
  font-size: 11px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.transit-page__stats :deep(.stat-tile__value) {
  margin-top: 10px;
  font-size: 30px;
}

.transit-page__stats :deep(.stat-tile__foot) {
  margin-top: 10px;
}

.transit-stage {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(340px, 0.9fr);
  gap: 20px;
  align-items: start;
}

.transit-stage__side {
  display: grid;
  gap: 20px;
}

.route-list,
.dispatch-feed {
  display: grid;
  gap: 14px;
}

.route-card {
  padding: 18px;
  border-radius: 20px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(246, 248, 252, 0.92));
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.route-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.route-card__head strong {
  display: block;
  font-size: 16px;
}

.route-card__head p {
  margin: 6px 0 0;
  color: var(--text-secondary);
  font-size: 12px;
}

.route-card__head span {
  padding: 8px 11px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.1);
  color: #0369a1;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.route-card__metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 16px;
}

.route-card__metrics div {
  padding: 12px;
  border-radius: 16px;
  background: white;
  border: 1px solid rgba(132, 146, 174, 0.1);
}

.route-card__metrics span {
  display: block;
  color: var(--text-secondary);
  font-size: 11px;
}

.route-card__metrics strong {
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
  .transit-stage,
  .ops-hero {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 960px) {
  .transit-page__stats,
  .route-card__metrics {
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
