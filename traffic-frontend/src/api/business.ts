import request from '@/utils/request'

import type { PageResponse } from '@/api/system'

export interface TrendPoint {
  label: string
  volume: number
}

export interface CongestionItem {
  roadSegmentId: number
  roadSegmentName: string
  level: string
  indexValue: number
}

export interface IntersectionRealtime {
  id: number
  name: string
  lng: number
  lat: number
  phaseCount: number
  status?: number
  currentVolume?: number
  avgSpeed?: number
  occupancy?: number
  suggestedCycle?: number
  signalState?: string
}

export interface BusRealtime {
  id: number
  plateNo: string
  lineId: number
  lineName: string
  status: string
  lng?: number
  lat?: number
  speed?: number
}

export interface DispatchRecord {
  id: number
  intersectionId?: number
  lineId?: number
  suggestedCycle?: number
  action?: string
  detail?: string
  reason?: string
  createdAt?: string
}

export interface AlertRecord {
  id: number
  ruleId?: number
  level: string
  content: string
  location?: string
  status: string
  createdAt?: string
  handledAt?: string
}

export interface DashboardSnapshot {
  totalFlow: number
  avgSpeed: number
  activeAlerts: number
  onlineBuses: number
  flowTrend: TrendPoint[]
  congestionTop5: CongestionItem[]
  intersections: IntersectionRealtime[]
  buses: BusRealtime[]
  alerts: AlertRecord[]
  signalDispatches: DispatchRecord[]
  busDispatches: DispatchRecord[]
}

export interface DiagnosticStatusRecord {
  key: string
  label: string
  level: 'HEALTHY' | 'WARN' | 'ERROR' | string
  detail: string
  updatedAt?: string
}

export interface MonitorDiagnostics {
  generatedAt?: string
  snapshotCached?: boolean
  totalFlow: number
  avgSpeed: number
  activeAlerts: number
  onlineBuses: number
  overallLevel?: 'HEALTHY' | 'WARN' | 'ERROR' | string
  healthyCount?: number
  warnCount?: number
  errorCount?: number
  intersectionCount: number
  roadSegmentCount: number
  signalPlanCount: number
  busLineCount: number
  busVehicleCount: number
  alertRuleCount: number
  pendingAlertCount: number
  recommendedActions: string[]
  statuses: DiagnosticStatusRecord[]
}

export interface IntersectionPayload {
  name: string
  lng: number
  lat: number
  phaseCount: number
  status: number
}

export interface SignalPlanRecord {
  id: number
  intersectionId: number
  planType: string
  phaseConfig?: string
  cycleLength?: number
  greenRatio?: number
  isActive: number
  createdAt?: string
}

export interface SignalPlanPayload {
  intersectionId: number
  planType: string
  phaseConfig?: string
  cycleLength?: number
  greenRatio?: number
  isActive: number
}

export interface BusLineRecord {
  id: number
  lineNo: string
  name: string
  stations?: string
  totalLength?: number
  status: number
}

export interface BusLinePayload {
  lineNo: string
  name: string
  stations?: string
  totalLength?: number
  status: number
}

export interface BusVehicleRecord {
  id: number
  plateNo: string
  lineId: number
  status: string
  lng?: number
  lat?: number
  speed?: number
  lastReportTime?: string
}

export interface BusVehiclePayload {
  plateNo: string
  lineId: number
  status: string
  lng?: number
  lat?: number
  speed?: number
}

export interface AlertRuleRecord {
  id: number
  name: string
  type: string
  conditionJson?: string
  level: string
  enabled: number
}

export interface AlertRulePayload {
  name: string
  type: string
  conditionJson?: string
  level: string
  enabled: number
}

export interface MonitorIntersectionOption {
  id: number
  name: string
  lng: number
  lat: number
}

export interface RoadSegmentOption {
  id: number
  name: string
  startId?: number
  endId?: number
  length?: number
  lanes?: number
}

export interface TrafficHistoryRecord {
  id: number
  intersectionId: number
  intersectionName: string
  direction: string
  volume: number
  speed: number
  occupancy: number
  timestamp: string
}

export interface CongestionHistoryRecord {
  id: number
  roadSegmentId: number
  roadSegmentName: string
  level: string
  indexValue: number
  timestamp: string
}

export interface SysLogRecord {
  id: number
  userId?: number
  username: string
  action: string
  ip?: string
  createdAt: string
}

export interface SysConfigRecord {
  id: number
  configKey: string
  configName: string
  configValue?: string
  category?: string
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface SysConfigPayload {
  configKey: string
  configName: string
  configValue?: string
  category?: string
  remark?: string
}

export function getDashboardSnapshotApi() {
  return request<DashboardSnapshot>({
    url: '/monitor/dashboard',
    method: 'get'
  })
}

export function getMonitorDiagnosticsApi() {
  return request<MonitorDiagnostics>({
    url: '/monitor/diagnostics',
    method: 'get'
  })
}

export function getIntersectionsApi(params: Record<string, unknown>) {
  return request<PageResponse<IntersectionRealtime>>({
    url: '/signal/intersections',
    method: 'get',
    params
  })
}

export function createIntersectionApi(data: IntersectionPayload) {
  return request<void>({
    url: '/signal/intersections',
    method: 'post',
    data
  })
}

export function updateIntersectionApi(id: number, data: IntersectionPayload) {
  return request<void>({
    url: `/signal/intersections/${id}`,
    method: 'put',
    data
  })
}

export function deleteIntersectionApi(id: number) {
  return request<void>({
    url: `/signal/intersections/${id}`,
    method: 'delete'
  })
}

export function getSignalPlansApi() {
  return request<SignalPlanRecord[]>({
    url: '/signal/plans',
    method: 'get'
  })
}

export function createSignalPlanApi(data: SignalPlanPayload) {
  return request<void>({
    url: '/signal/plans',
    method: 'post',
    data
  })
}

export function updateSignalPlanApi(id: number, data: SignalPlanPayload) {
  return request<void>({
    url: `/signal/plans/${id}`,
    method: 'put',
    data
  })
}

export function deleteSignalPlanApi(id: number) {
  return request<void>({
    url: `/signal/plans/${id}`,
    method: 'delete'
  })
}

export function getBusLinesApi(params: Record<string, unknown>) {
  return request<PageResponse<BusLineRecord>>({
    url: '/transit/lines',
    method: 'get',
    params
  })
}

export function createBusLineApi(data: BusLinePayload) {
  return request<void>({
    url: '/transit/lines',
    method: 'post',
    data
  })
}

export function updateBusLineApi(id: number, data: BusLinePayload) {
  return request<void>({
    url: `/transit/lines/${id}`,
    method: 'put',
    data
  })
}

export function deleteBusLineApi(id: number) {
  return request<void>({
    url: `/transit/lines/${id}`,
    method: 'delete'
  })
}

export function getBusVehiclesApi(params: Record<string, unknown>) {
  return request<PageResponse<BusVehicleRecord>>({
    url: '/transit/vehicles',
    method: 'get',
    params
  })
}

export function createBusVehicleApi(data: BusVehiclePayload) {
  return request<void>({
    url: '/transit/vehicles',
    method: 'post',
    data
  })
}

export function updateBusVehicleApi(id: number, data: BusVehiclePayload) {
  return request<void>({
    url: `/transit/vehicles/${id}`,
    method: 'put',
    data
  })
}

export function deleteBusVehicleApi(id: number) {
  return request<void>({
    url: `/transit/vehicles/${id}`,
    method: 'delete'
  })
}

export function getBusDispatchesApi() {
  return request<DispatchRecord[]>({
    url: '/transit/dispatches',
    method: 'get'
  })
}

export function getAlertRulesApi(params: Record<string, unknown>) {
  return request<PageResponse<AlertRuleRecord>>({
    url: '/alert/rules',
    method: 'get',
    params
  })
}

export function createAlertRuleApi(data: AlertRulePayload) {
  return request<void>({
    url: '/alert/rules',
    method: 'post',
    data
  })
}

export function updateAlertRuleApi(id: number, data: AlertRulePayload) {
  return request<void>({
    url: `/alert/rules/${id}`,
    method: 'put',
    data
  })
}

export function deleteAlertRuleApi(id: number) {
  return request<void>({
    url: `/alert/rules/${id}`,
    method: 'delete'
  })
}

export function getAlertRecordsApi(params: Record<string, unknown>) {
  return request<PageResponse<AlertRecord>>({
    url: '/alert/records',
    method: 'get',
    params
  })
}

export function handleAlertRecordApi(id: number, status: string) {
  return request<void>({
    url: `/alert/records/${id}/handle`,
    method: 'put',
    data: { status }
  })
}

export function getMonitorIntersectionsApi() {
  return request<MonitorIntersectionOption[]>({
    url: '/monitor/intersections',
    method: 'get'
  })
}

export function getRoadSegmentsApi() {
  return request<RoadSegmentOption[]>({
    url: '/monitor/road-segments',
    method: 'get'
  })
}

export function getTrafficHistoryApi(params: Record<string, unknown>) {
  return request<PageResponse<TrafficHistoryRecord>>({
    url: '/monitor/traffic-history',
    method: 'get',
    params
  })
}

export function exportTrafficHistoryApi(params: Record<string, unknown>) {
  return request<Blob>({
    url: '/monitor/traffic-history/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

export function getCongestionHistoryApi(params: Record<string, unknown>) {
  return request<PageResponse<CongestionHistoryRecord>>({
    url: '/monitor/congestion-history',
    method: 'get',
    params
  })
}

export function getSystemLogsApi(params: Record<string, unknown>) {
  return request<PageResponse<SysLogRecord>>({
    url: '/system/logs',
    method: 'get',
    params
  })
}

export function getSystemConfigsApi(params: Record<string, unknown>) {
  return request<PageResponse<SysConfigRecord>>({
    url: '/system/configs',
    method: 'get',
    params
  })
}

export function createSystemConfigApi(data: SysConfigPayload) {
  return request<void>({
    url: '/system/configs',
    method: 'post',
    data
  })
}

export function updateSystemConfigApi(id: number, data: SysConfigPayload) {
  return request<void>({
    url: `/system/configs/${id}`,
    method: 'put',
    data
  })
}

export function deleteSystemConfigApi(id: number) {
  return request<void>({
    url: `/system/configs/${id}`,
    method: 'delete'
  })
}
