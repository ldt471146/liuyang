<template>
  <div ref="shellRef" class="map-shell panel-card" :class="{ 'map-shell--fullscreen': isFullscreen }">
    <div class="map-shell__header">
      <div>
        <h3>{{ title }}</h3>
        <p>{{ subtitleText }}</p>
      </div>
      <div class="map-shell__header-actions">
        <div class="map-shell__legend">
          <span><i class="legend-dot legend-dot--sky"></i>路口</span>
          <span><i class="legend-dot legend-dot--violet"></i>公交</span>
          <span><i class="legend-dot legend-dot--amber"></i>优先路径</span>
        </div>
        <el-button v-if="showExpand" plain class="map-shell__expand" @click="toggleFullscreen">
          {{ isFullscreen ? '退出大屏' : '大屏查看' }}
        </el-button>
      </div>
    </div>

    <div ref="mapRef" class="map-shell__canvas" :style="{ minHeight: `${minHeight}px` }">
      <div v-if="isMockMode" class="mock-map">
        <div v-for="item in positionedIntersections" :key="`i-${item.id}`" class="mock-map__marker" :style="item.style">
          <span>{{ item.name }}</span>
        </div>
        <div v-for="bus in positionedBuses" :key="`b-${bus.id}`" class="mock-map__bus" :style="bus.style">
          {{ bus.plateNo }}
        </div>
        <div v-if="mockRoute" class="mock-map__route" :style="mockRoute.style"></div>
      </div>

      <div v-if="priorityRouteLabel" class="map-shell__route-hint">
        <strong>{{ priorityRouteLabel }}</strong>
        <p>地图已叠加应急优先路径</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

import type { BusRealtime, IntersectionRealtime } from '@/api/business'

interface PriorityRoute {
  start: { lng: number; lat: number; label: string }
  end: { lng: number; lat: number; label: string }
  label?: string
}

declare global {
  interface Window {
    _AMapSecurityConfig?: Record<string, unknown>
    AMapLoader?: {
      load: (options: Record<string, unknown>) => Promise<any>
    }
    AMap?: any
  }
}

let loaderPromise: Promise<void> | undefined

const props = withDefaults(
  defineProps<{
    intersections: IntersectionRealtime[]
    buses?: BusRealtime[]
    priorityRoute?: PriorityRoute | null
    title?: string
    subtitle?: string
    minHeight?: number
    showExpand?: boolean
  }>(),
  {
    buses: () => [],
    priorityRoute: null,
    title: '城市交通态势图',
    subtitle: '',
    minHeight: 420,
    showExpand: true
  }
)

const emit = defineEmits<{
  routeResolved: [{ distance: number; duration: number }]
}>()

const shellRef = ref<HTMLElement | null>(null)
const mapRef = ref<HTMLElement | null>(null)
const isMockMode = ref(true)
const isFullscreen = ref(false)

let mapInstance: any
let heatmapLayer: any
let infoWindow: any
let drivingInstance: any
const intersectionMarkers = new Map<number, any>()
const busMarkers = new Map<number, any>()
let lastRouteSignature = ''
let lastFitSignature = ''
let routeSearchToken = 0

onMounted(async () => {
  document.addEventListener('fullscreenchange', syncFullscreenState)
  const key = import.meta.env.VITE_AMAP_KEY
  const securityCode = import.meta.env.VITE_AMAP_SECURITY_CODE
  if (!key || !mapRef.value) {
    return
  }

  if (securityCode) {
    window._AMapSecurityConfig = { securityJsCode: securityCode }
  }

  try {
    await loadAMap(key)
    isMockMode.value = !window.AMap
    renderMap({ fitView: true, forceRoute: true })
  } catch {
    isMockMode.value = true
  }
})

watch(
  () => props.intersections,
  () => {
    if (!isMockMode.value) {
      syncIntersectionMarkers()
      syncHeatmap()
      fitViewIfNeeded()
    }
  },
  { deep: false }
)

watch(
  () => props.buses,
  () => {
    if (!isMockMode.value) {
      syncBusMarkers()
      fitViewIfNeeded()
    }
  },
  { deep: false }
)

watch(
  () => props.priorityRoute,
  () => {
    if (!isMockMode.value) {
      syncPriorityRoute()
    }
  },
  { deep: true }
)

onBeforeUnmount(() => {
  document.removeEventListener('fullscreenchange', syncFullscreenState)
  clearMarkerCollection(intersectionMarkers)
  clearMarkerCollection(busMarkers)
  heatmapLayer?.setMap?.(null)
  drivingInstance?.clear?.()
  mapInstance?.destroy?.()
})

const subtitleText = computed(() => {
  if (props.subtitle) return props.subtitle
  return isMockMode.value
    ? '地图服务暂不可用，已自动切换为平台态势底图并保留调度标记'
    : '已接入实时地图服务，支持热力展示、实时弹窗和优先通行路径'
})

const bounds = computed(() => {
  const points = [
    ...props.intersections,
    ...props.buses.filter((bus) => bus.lng && bus.lat),
    ...(props.priorityRoute
      ? [
          { lng: props.priorityRoute.start.lng, lat: props.priorityRoute.start.lat },
          { lng: props.priorityRoute.end.lng, lat: props.priorityRoute.end.lat }
        ]
      : [])
  ]
  const lngs = points.map((item) => Number(item.lng))
  const lats = points.map((item) => Number(item.lat))
  return {
    minLng: Math.min(...lngs, 121.45),
    maxLng: Math.max(...lngs, 121.53),
    minLat: Math.min(...lats, 31.22),
    maxLat: Math.max(...lats, 31.25)
  }
})

const positionedIntersections = computed(() =>
  props.intersections.map((item) => ({
    id: item.id,
    name: item.name,
    style: positionStyle(Number(item.lng), Number(item.lat))
  }))
)

const positionedBuses = computed(() =>
  props.buses
    .filter((item) => item.lng && item.lat)
    .map((item) => ({
      id: item.id,
      plateNo: item.plateNo,
      style: positionStyle(Number(item.lng), Number(item.lat))
    }))
)

const mockRoute = computed(() => {
  if (!props.priorityRoute) return null
  const start = positionPercent(props.priorityRoute.start.lng, props.priorityRoute.start.lat)
  const end = positionPercent(props.priorityRoute.end.lng, props.priorityRoute.end.lat)
  const dx = end.x - start.x
  const dy = end.y - start.y
  const length = Math.sqrt(dx * dx + dy * dy)
  const angle = (Math.atan2(dy, dx) * 180) / Math.PI
  return {
    style: {
      left: `${start.x}%`,
      top: `${start.y}%`,
      width: `${length}%`,
      transform: `translateY(-50%) rotate(${angle}deg)`
    }
  }
})

const priorityRouteLabel = computed(() => props.priorityRoute?.label || '')

function loadAMap(key: string) {
  if (loaderPromise) {
    return loaderPromise
  }
  loaderPromise = new Promise<void>((resolve, reject) => {
    const finalize = () => {
      window.AMapLoader
        ?.load({
          key,
          version: '2.0',
          plugins: ['AMap.Scale', 'AMap.ToolBar', 'AMap.HeatMap', 'AMap.Driving']
        })
        .then((AMap) => {
          window.AMap = AMap
          resolve()
        })
        .catch(reject)
    }

    if (window.AMapLoader) {
      finalize()
      return
    }

    const script = document.createElement('script')
    script.src = 'https://webapi.amap.com/loader.js'
    script.onload = finalize
    script.onerror = () => reject(new Error('高德地图加载失败'))
    document.head.appendChild(script)
  })
  return loaderPromise
}

function renderMap(options?: { fitView?: boolean; forceRoute?: boolean }) {
  if (!window.AMap || !mapRef.value) {
    return
  }

  const center = props.intersections[0]
    ? [Number(props.intersections[0].lng), Number(props.intersections[0].lat)]
    : [121.47, 31.23]

  if (!mapInstance) {
    mapInstance = new window.AMap.Map(mapRef.value, {
      zoom: 12,
      center,
      mapStyle: 'amap://styles/darkblue'
    })
    mapInstance.addControl(new window.AMap.Scale())
    mapInstance.addControl(new window.AMap.ToolBar({ position: 'RB' }))
    infoWindow = new window.AMap.InfoWindow({
      offset: new window.AMap.Pixel(0, -24)
    })
  }

  syncIntersectionMarkers()
  syncBusMarkers()
  syncHeatmap()
  syncPriorityRoute(Boolean(options?.forceRoute))
  fitViewIfNeeded(Boolean(options?.fitView))
}

function syncIntersectionMarkers() {
  if (!mapInstance) {
    return
  }

  const nextIds = new Set<number>()
  props.intersections.forEach((item) => {
    nextIds.add(item.id)
    const position = [Number(item.lng), Number(item.lat)]
    let marker = intersectionMarkers.get(item.id)

    if (!marker) {
      marker = new window.AMap.Marker({
        position,
        title: item.name,
        anchor: 'bottom-center',
        content: buildIntersectionMarker(item),
        extData: item
      })
      marker.on('click', () => {
        const current = marker.getExtData?.() || item
        infoWindow.setContent(buildIntersectionInfo(current))
        infoWindow.open(mapInstance, marker.getPosition())
      })
      marker.setMap(mapInstance)
      intersectionMarkers.set(item.id, marker)
      return
    }

    marker.setPosition?.(position)
    marker.setTitle?.(item.name)
    marker.setContent?.(buildIntersectionMarker(item))
    marker.setExtData?.(item)
  })

  removeStaleMarkers(intersectionMarkers, nextIds)
}

function syncBusMarkers() {
  if (!mapInstance) {
    return
  }

  const nextIds = new Set<number>()
  props.buses
    .filter((item) => item.lng && item.lat)
    .forEach((item) => {
      nextIds.add(item.id)
      const position = [Number(item.lng), Number(item.lat)]
      let marker = busMarkers.get(item.id)

      if (!marker) {
        marker = new window.AMap.Marker({
          position,
          title: item.plateNo,
          anchor: 'bottom-center',
          content: buildBusMarker(item)
        })
        marker.setMap(mapInstance)
        busMarkers.set(item.id, marker)
        return
      }

      marker.setPosition?.(position)
      marker.setTitle?.(item.plateNo)
      marker.setContent?.(buildBusMarker(item))
    })

  removeStaleMarkers(busMarkers, nextIds)
}

function syncHeatmap() {
  if (!window.AMap?.HeatMap || !mapInstance) {
    return
  }
  const data = props.intersections
    .filter((item) => item.currentVolume && item.currentVolume > 0)
    .map((item) => ({
      lng: Number(item.lng),
      lat: Number(item.lat),
      count: item.currentVolume || 0
    }))
  if (!data.length) {
    if (heatmapLayer) {
      heatmapLayer.setDataSet({ data: [], max: 100 })
    }
    return
  }

  if (!heatmapLayer) {
    heatmapLayer = new window.AMap.HeatMap(mapInstance, {
      radius: 34,
      opacity: [0.18, 0.78],
      gradient: {
        0.2: '#38bdf8',
        0.45: '#60a5fa',
        0.7: '#f59e0b',
        1.0: '#ef4444'
      }
    })
  }

  heatmapLayer.setDataSet({
    data,
    max: Math.max(...data.map((item) => item.count), 100)
  })
}

function syncPriorityRoute(force = false) {
  const route = props.priorityRoute
  if (!route || !window.AMap?.Driving || !mapInstance) {
    routeSearchToken += 1
    emit('routeResolved', { distance: 0, duration: 0 })
    drivingInstance?.clear?.()
    lastRouteSignature = ''
    return
  }

  const signature = buildRouteSignature(route)
  if (!force && signature === lastRouteSignature) {
    return
  }

  if (!drivingInstance) {
    drivingInstance = new window.AMap.Driving({
      map: mapInstance,
      hideMarkers: false,
      policy: 0
    })
  }

  lastRouteSignature = signature
  drivingInstance.clear?.()
  const requestToken = ++routeSearchToken
  drivingInstance.search(
    [route.start.lng, route.start.lat],
    [route.end.lng, route.end.lat],
    (status: string, result: any) => {
      if (requestToken !== routeSearchToken) {
        return
      }
      if (status !== 'complete' || !result?.routes?.length) {
        emit('routeResolved', { distance: 0, duration: 0 })
        return
      }
      const route = result.routes[0]
      emit('routeResolved', {
        distance: route.distance || 0,
        duration: route.time || 0
      })
      window.setTimeout(() => {
        mapInstance?.setFitView?.()
      }, 60)
    }
  )
}

async function toggleFullscreen() {
  if (!shellRef.value) return

  if (document.fullscreenElement === shellRef.value) {
    await document.exitFullscreen()
    return
  }

  if (shellRef.value.requestFullscreen) {
    await shellRef.value.requestFullscreen()
  }
}

function syncFullscreenState() {
  isFullscreen.value = document.fullscreenElement === shellRef.value
  window.setTimeout(() => {
    mapInstance?.resize?.()
    mapInstance?.setFitView?.()
  }, 60)
}

function fitViewIfNeeded(force = false) {
  if (!mapInstance) {
    return
  }

  const signature = [
    props.intersections.length,
    props.buses.filter((item) => item.lng && item.lat).length,
    props.priorityRoute ? buildRouteSignature(props.priorityRoute) : 'no-route'
  ].join(':')

  if (!force && signature === lastFitSignature) {
    return
  }

  lastFitSignature = signature
  mapInstance.setFitView?.()
}

function buildRouteSignature(route: PriorityRoute) {
  return [
    roundCoordinate(route.start.lng),
    roundCoordinate(route.start.lat),
    roundCoordinate(route.end.lng),
    roundCoordinate(route.end.lat),
    route.label || ''
  ].join(':')
}

function roundCoordinate(value: number) {
  return value.toFixed(3)
}

function removeStaleMarkers(store: Map<number, any>, nextIds: Set<number>) {
  store.forEach((marker, id) => {
    if (nextIds.has(id)) {
      return
    }
    marker.setMap?.(null)
    store.delete(id)
  })
}

function clearMarkerCollection(store: Map<number, any>) {
  store.forEach((marker) => marker.setMap?.(null))
  store.clear()
}

function buildIntersectionMarker(item: IntersectionRealtime) {
  const tone =
    (item.currentVolume || 0) >= 240 ? '#f97316' : (item.currentVolume || 0) >= 180 ? '#eab308' : '#38bdf8'
  return `
    <div style="display:flex;align-items:center;gap:8px;padding:8px 12px;border-radius:999px;background:rgba(15,23,42,0.88);border:1px solid ${tone};box-shadow:0 14px 34px rgba(15,23,42,0.3);">
      <span style="width:10px;height:10px;border-radius:999px;background:${tone};box-shadow:0 0 14px ${tone};"></span>
      <strong style="font-size:12px;color:#f8fafc;font-weight:600;white-space:nowrap;">${item.name}</strong>
    </div>
  `
}

function buildBusMarker(item: BusRealtime) {
  return `
    <div style="padding:7px 10px;border-radius:14px;background:rgba(99,102,241,0.92);border:1px solid rgba(196,181,253,0.82);color:#fff;font-size:11px;font-weight:700;box-shadow:0 14px 30px rgba(79,70,229,0.28);">
      ${item.plateNo}
    </div>
  `
}

function buildIntersectionInfo(item: IntersectionRealtime) {
  return `
    <div style="min-width:220px;padding:6px 4px;color:#0f172a;">
      <strong style="display:block;font-size:14px;margin-bottom:6px;">${item.name}</strong>
      <div style="display:grid;gap:4px;font-size:12px;color:#334155;">
        <span>实时流量：${item.currentVolume ?? 0}</span>
        <span>平均速度：${item.avgSpeed ?? 0} km/h</span>
        <span>占有率：${item.occupancy ?? 0}%</span>
        <span>建议周期：${item.suggestedCycle ?? '--'} 秒</span>
      </div>
    </div>
  `
}

function positionStyle(lng: number, lat: number) {
  const point = positionPercent(lng, lat)
  return {
    left: `${point.x}%`,
    top: `${point.y}%`
  }
}

function positionPercent(lng: number, lat: number) {
  const { minLng, maxLng, minLat, maxLat } = bounds.value
  return {
    x: ((lng - minLng) / Math.max(maxLng - minLng, 0.0001)) * 88 + 4,
    y: ((maxLat - lat) / Math.max(maxLat - minLat, 0.0001)) * 82 + 6
  }
}
</script>

<style scoped>
.map-shell {
  padding: 22px;
}

.map-shell__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.map-shell__header-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 12px;
}

.map-shell__header h3 {
  margin: 0;
  font-family: 'Rajdhani', sans-serif;
  font-size: 24px;
}

.map-shell__header p {
  margin: 8px 0 0;
  color: var(--text-secondary);
  font-size: 13px;
}

.map-shell__legend {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: var(--text-secondary);
  font-size: 12px;
}

.map-shell__legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  display: inline-block;
}

.legend-dot--sky {
  background: #38bdf8;
}

.legend-dot--violet {
  background: #8b5cf6;
}

.legend-dot--amber {
  background: #f59e0b;
}

.map-shell__canvas {
  margin-top: 18px;
  min-height: 420px;
  border-radius: 24px;
  overflow: hidden;
  background:
    linear-gradient(rgba(255, 255, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px),
    linear-gradient(145deg, rgba(15, 23, 42, 0.96), rgba(30, 41, 59, 0.94));
  background-size: 46px 46px, 46px 46px, cover;
  position: relative;
}

.map-shell__expand {
  border-color: rgba(148, 163, 184, 0.24);
  background: rgba(255, 255, 255, 0.84);
}

.map-shell__route-hint {
  position: absolute;
  right: 18px;
  bottom: 18px;
  padding: 14px 16px;
  border-radius: 18px;
  background: rgba(15, 23, 42, 0.78);
  border: 1px solid rgba(245, 158, 11, 0.28);
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.24);
  backdrop-filter: blur(10px);
}

.map-shell__route-hint strong {
  display: block;
  color: #f8fafc;
  font-size: 13px;
}

.map-shell__route-hint p {
  margin: 4px 0 0;
  color: var(--text-secondary);
  font-size: 12px;
}

.mock-map {
  position: absolute;
  inset: 0;
}

.mock-map__marker,
.mock-map__bus {
  position: absolute;
  transform: translate(-50%, -50%);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
}

.mock-map__marker span {
  padding: 8px 12px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.18);
  color: #e0f2fe;
  border: 1px solid rgba(56, 189, 248, 0.35);
  font-size: 12px;
}

.mock-map__bus {
  padding: 6px 10px;
  border-radius: 12px;
  background: rgba(99, 102, 241, 0.24);
  border: 1px solid rgba(129, 140, 248, 0.4);
  color: white;
  font-size: 11px;
}

.mock-map__route {
  position: absolute;
  height: 4px;
  transform-origin: left center;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(245, 158, 11, 0.15), rgba(245, 158, 11, 0.95));
  box-shadow: 0 0 16px rgba(245, 158, 11, 0.5);
}

.map-shell:fullscreen,
.map-shell--fullscreen {
  width: 100%;
  height: 100%;
  padding: 28px;
  border-radius: 0;
  background: rgba(10, 15, 28, 0.96);
}

.map-shell:fullscreen .map-shell__header h3,
.map-shell--fullscreen .map-shell__header h3 {
  color: #f8fafc;
  font-size: 30px;
}

.map-shell:fullscreen .map-shell__header p,
.map-shell--fullscreen .map-shell__header p,
.map-shell:fullscreen .map-shell__legend,
.map-shell--fullscreen .map-shell__legend {
  color: rgba(226, 232, 240, 0.84);
}

.map-shell:fullscreen .map-shell__canvas,
.map-shell--fullscreen .map-shell__canvas {
  min-height: calc(100vh - 148px) !important;
  height: calc(100vh - 148px);
  border-radius: 28px;
}

@media (max-width: 960px) {
  .map-shell__header {
    flex-direction: column;
  }

  .map-shell__header-actions {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
