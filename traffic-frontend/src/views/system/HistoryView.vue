<template>
  <div class="page-shell history-page">
    <section class="history-hero panel-card">
      <div class="history-hero__copy">
        <span class="history-hero__eyebrow">运行档案</span>
        <h2>运行记录中心</h2>
        <p>
          集中检索交通流、拥堵和操作日志，支持按时间、路口和路段回溯运行状态与处置过程。
        </p>
      </div>

      <div class="history-overview">
        <article class="history-overview__card history-overview__card--traffic">
          <span>交通流记录</span>
          <strong>{{ traffic.total }}</strong>
          <p>当前页总流量 {{ currentTrafficVolume }}</p>
        </article>
        <article class="history-overview__card history-overview__card--congestion">
          <span>拥堵记录</span>
          <strong>{{ congestion.total }}</strong>
          <p>当前页峰值指数 {{ maxCongestionIndex }}</p>
        </article>
        <article class="history-overview__card history-overview__card--logs">
          <span>操作日志</span>
          <strong>{{ logs.total }}</strong>
          <p>当前页动作条数 {{ logs.records.length }}</p>
        </article>
      </div>
    </section>

    <PanelCard title="记录检索台" description="统一筛选、查看和导出运行归档数据，保持检索路径清晰一致">
      <el-tabs v-model="activeTab" class="history-tabs">
        <el-tab-pane label="交通流历史" name="traffic">
          <div class="history-pane__summary history-pane__summary--traffic">
            <div>
              <span>当前页总流量</span>
              <strong>{{ currentTrafficVolume }}</strong>
            </div>
            <div>
              <span>当前页最高速度</span>
              <strong>{{ maxTrafficSpeed }} km/h</strong>
            </div>
            <div>
              <span>导出能力</span>
              <strong>CSV</strong>
            </div>
          </div>

          <div class="history-toolbar">
            <div class="table-toolbar__actions">
              <el-select v-model="trafficFilter.intersectionId" clearable placeholder="选择路口" class="history-select">
                <el-option v-for="item in intersections" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
              <el-date-picker
                v-model="trafficFilter.range"
                type="datetimerange"
                value-format="YYYY-MM-DDTHH:mm:ss"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                class="history-range"
              />
              <el-button @click="loadTrafficHistory">查询</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button @click="loadTrafficHistory">刷新</el-button>
              <el-button type="primary" @click="exportTrafficHistory">导出表格</el-button>
            </div>
          </div>

          <el-table :data="traffic.records" stripe class="history-table">
            <el-table-column prop="intersectionName" label="路口" min-width="220" show-overflow-tooltip />
            <el-table-column prop="direction" label="方向" width="110" align="center" />
            <el-table-column prop="volume" label="流量" width="110" align="center" />
            <el-table-column prop="speed" label="速度" width="120" align="center" />
            <el-table-column prop="occupancy" label="占有率" width="120" align="center" />
            <el-table-column prop="timestamp" label="采样时间" min-width="200" />
          </el-table>

          <div class="pagination-wrap">
            <el-pagination
              background
              layout="prev, pager, next, total"
              :current-page="traffic.current"
              :page-size="traffic.size"
              :total="traffic.total"
              @current-change="handleTrafficPage"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="拥堵历史" name="congestion">
          <div class="history-pane__summary history-pane__summary--congestion">
            <div>
              <span>峰值拥堵指数</span>
              <strong>{{ maxCongestionIndex }}</strong>
            </div>
            <div>
              <span>高等级记录</span>
              <strong>{{ severeCongestionCount }}</strong>
            </div>
            <div>
              <span>当前页记录</span>
              <strong>{{ congestion.records.length }}</strong>
            </div>
          </div>

          <div class="history-toolbar">
            <div class="table-toolbar__actions">
              <el-select v-model="congestionFilter.roadSegmentId" clearable placeholder="选择路段" class="history-select">
                <el-option v-for="item in roadSegments" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
              <el-date-picker
                v-model="congestionFilter.range"
                type="datetimerange"
                value-format="YYYY-MM-DDTHH:mm:ss"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                class="history-range"
              />
              <el-button @click="loadCongestionHistory">查询</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button @click="loadCongestionHistory">刷新</el-button>
            </div>
          </div>

          <el-table :data="congestion.records" stripe class="history-table">
            <el-table-column prop="roadSegmentName" label="路段" min-width="220" show-overflow-tooltip />
            <el-table-column prop="level" label="等级" width="120" align="center" />
            <el-table-column prop="indexValue" label="拥堵指数" width="120" align="center" />
            <el-table-column prop="timestamp" label="采样时间" min-width="200" />
          </el-table>

          <div class="pagination-wrap">
            <el-pagination
              background
              layout="prev, pager, next, total"
              :current-page="congestion.current"
              :page-size="congestion.size"
              :total="congestion.total"
              @current-change="handleCongestionPage"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="操作日志" name="logs">
          <div class="history-pane__summary history-pane__summary--logs">
            <div>
              <span>当前页日志数</span>
              <strong>{{ logs.records.length }}</strong>
            </div>
            <div>
              <span>最近一次操作</span>
              <strong>{{ formatDate(logs.records[0]?.createdAt) }}</strong>
            </div>
            <div>
              <span>检索字段</span>
              <strong>动作 / 人员 / IP</strong>
            </div>
          </div>

          <div class="history-toolbar">
            <div class="table-toolbar__actions">
              <el-input v-model="logKeyword" placeholder="搜索日志动作" clearable class="history-search" @keyup.enter="loadLogs" />
              <el-button @click="loadLogs">查询</el-button>
            </div>
            <div class="table-toolbar__actions">
              <el-button @click="loadLogs">刷新</el-button>
            </div>
          </div>

          <el-table :data="logs.records" stripe class="history-table">
            <el-table-column prop="username" label="操作人" width="140" align="center" />
            <el-table-column prop="action" label="动作" min-width="260" show-overflow-tooltip />
            <el-table-column prop="ip" label="IP" width="160" align="center" />
            <el-table-column prop="createdAt" label="时间" min-width="200" />
          </el-table>

          <div class="pagination-wrap">
            <el-pagination
              background
              layout="prev, pager, next, total"
              :current-page="logs.current"
              :page-size="logs.size"
              :total="logs.total"
              @current-change="handleLogPage"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </PanelCard>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'

import {
  exportTrafficHistoryApi,
  getCongestionHistoryApi,
  getMonitorIntersectionsApi,
  getRoadSegmentsApi,
  getSystemLogsApi,
  getTrafficHistoryApi,
  type CongestionHistoryRecord,
  type MonitorIntersectionOption,
  type RoadSegmentOption,
  type SysLogRecord,
  type TrafficHistoryRecord
} from '@/api/business'
import type { PageResponse } from '@/api/system'
import PanelCard from '@/components/PanelCard.vue'

const activeTab = ref('traffic')
const intersections = ref<MonitorIntersectionOption[]>([])
const roadSegments = ref<RoadSegmentOption[]>([])
const logKeyword = ref('')

const traffic = reactive<PageResponse<TrafficHistoryRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 10
})

const congestion = reactive<PageResponse<CongestionHistoryRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 10
})

const logs = reactive<PageResponse<SysLogRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 10
})

const trafficFilter = reactive<{
  intersectionId?: number
  range: string[]
}>({
  intersectionId: undefined,
  range: []
})

const congestionFilter = reactive<{
  roadSegmentId?: number
  range: string[]
}>({
  roadSegmentId: undefined,
  range: []
})

const currentTrafficVolume = computed(() => traffic.records.reduce((sum, item) => sum + item.volume, 0))
const maxTrafficSpeed = computed(() => Math.max(...traffic.records.map((item) => item.speed), 0))
const maxCongestionIndex = computed(() => Math.max(...congestion.records.map((item) => item.indexValue), 0))
const severeCongestionCount = computed(() =>
  congestion.records.filter((item) => ['SEVERE', 'HIGH', '严重', '高'].includes(item.level)).length
)

onMounted(async () => {
  const [intersectionList, roadList] = await Promise.all([getMonitorIntersectionsApi(), getRoadSegmentsApi()])
  intersections.value = intersectionList
  roadSegments.value = roadList
  await Promise.all([loadTrafficHistory(), loadCongestionHistory(), loadLogs()])
})

async function loadTrafficHistory() {
  Object.assign(
    traffic,
    await getTrafficHistoryApi({
      current: traffic.current,
      size: traffic.size,
      intersectionId: trafficFilter.intersectionId,
      startTime: trafficFilter.range[0],
      endTime: trafficFilter.range[1]
    })
  )
}

async function loadCongestionHistory() {
  Object.assign(
    congestion,
    await getCongestionHistoryApi({
      current: congestion.current,
      size: congestion.size,
      roadSegmentId: congestionFilter.roadSegmentId,
      startTime: congestionFilter.range[0],
      endTime: congestionFilter.range[1]
    })
  )
}

async function loadLogs() {
  Object.assign(logs, await getSystemLogsApi({ current: logs.current, size: logs.size, keyword: logKeyword.value }))
}

async function exportTrafficHistory() {
  const blob = await exportTrafficHistoryApi({
    intersectionId: trafficFilter.intersectionId,
    startTime: trafficFilter.range[0],
    endTime: trafficFilter.range[1]
  })
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `traffic-history-${Date.now()}.csv`
  link.click()
  window.URL.revokeObjectURL(url)
  ElMessage.success('历史交通流导出完成')
}

function handleTrafficPage(page: number) {
  traffic.current = page
  loadTrafficHistory()
}

function handleCongestionPage(page: number) {
  congestion.current = page
  loadCongestionHistory()
}

function handleLogPage(page: number) {
  logs.current = page
  loadLogs()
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
.history-page {
  gap: 22px;
}

.history-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(360px, 1fr);
  gap: 24px;
  padding: 28px;
}

.history-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(99, 102, 241, 0.1);
  color: var(--accent);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.history-hero__copy h2 {
  margin: 16px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 40px;
  line-height: 0.96;
}

.history-hero__copy p {
  margin: 0;
  max-width: 720px;
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.75;
}

.history-overview {
  display: grid;
  gap: 14px;
}

.history-overview__card {
  padding: 18px 18px 16px;
  border-radius: 20px;
  background: white;
  border: 1px solid rgba(132, 146, 174, 0.14);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.72);
  border-top-width: 4px;
}

.history-overview__card span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.history-overview__card strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 32px;
  line-height: 1;
}

.history-overview__card p {
  margin: 10px 0 0;
  font-size: 13px;
}

.history-overview__card--traffic {
  border-top-color: #0ea5e9;
}

.history-overview__card--traffic strong,
.history-overview__card--traffic p {
  color: #075985;
}

.history-overview__card--congestion {
  border-top-color: #f59e0b;
}

.history-overview__card--congestion strong,
.history-overview__card--congestion p {
  color: #9a3412;
}

.history-overview__card--logs {
  border-top-color: #6366f1;
}

.history-overview__card--logs strong,
.history-overview__card--logs p {
  color: #3730a3;
}

.history-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.history-tabs :deep(.el-tabs__header) {
  margin-bottom: 20px;
}

.history-tabs :deep(.el-tabs__item) {
  height: 42px;
  padding: 0 18px;
  font-weight: 700;
}

.history-pane__summary {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.history-pane__summary > div {
  padding: 16px 18px;
  border-radius: 18px;
  background: white;
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.history-pane__summary span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.history-pane__summary strong {
  display: block;
  margin-top: 8px;
  font-size: 18px;
}

.history-pane__summary--traffic strong {
  color: #0369a1;
}

.history-pane__summary--congestion strong {
  color: #9a3412;
}

.history-pane__summary--logs strong {
  color: #3730a3;
}

.history-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px;
  margin-bottom: 18px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(247, 250, 255, 0.96), rgba(240, 244, 252, 0.92));
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.history-select {
  width: 220px;
}

.history-range {
  width: 360px;
}

.history-search {
  width: 260px;
}

.history-table :deep(.el-table__cell) {
  padding-top: 16px;
  padding-bottom: 16px;
}

.history-table :deep(.el-table__header-wrapper th) {
  color: #243042;
  font-weight: 700;
}

.history-table :deep(.cell) {
  font-size: 13px;
  line-height: 1.6;
  color: #243042;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 1280px) {
  .history-hero,
  .history-pane__summary {
    grid-template-columns: 1fr;
  }

  .history-select,
  .history-range,
  .history-search {
    width: 100%;
  }
}
</style>
