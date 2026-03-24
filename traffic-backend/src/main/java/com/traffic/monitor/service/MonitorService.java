package com.traffic.monitor.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.traffic.alert.mapper.AlertRecordMapper;
import com.traffic.alert.mapper.AlertRuleMapper;
import com.traffic.alert.entity.AlertRecord;
import com.traffic.alert.entity.AlertRule;
import com.traffic.alert.service.AlertService;
import com.traffic.common.api.PageResponse;
import com.traffic.data.entity.Congestion;
import com.traffic.data.entity.TrafficFlow;
import com.traffic.data.entity.VehicleGps;
import com.traffic.data.mapper.CongestionMapper;
import com.traffic.data.mapper.TrafficFlowMapper;
import com.traffic.data.mapper.VehicleGpsMapper;
import com.traffic.monitor.vo.BusVehicleRealtimeVo;
import com.traffic.monitor.vo.DiagnosticStatusVo;
import com.traffic.monitor.dto.CongestionHistoryQuery;
import com.traffic.monitor.dto.TrafficHistoryQuery;
import com.traffic.monitor.vo.CongestionHistoryItemVo;
import com.traffic.monitor.vo.CongestionVo;
import com.traffic.monitor.vo.DashboardSnapshotVo;
import com.traffic.monitor.vo.IntersectionRealtimeVo;
import com.traffic.monitor.vo.MonitorDiagnosticsVo;
import com.traffic.monitor.vo.TrafficFlowHistoryVo;
import com.traffic.monitor.vo.TrendPointVo;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.entity.SignalDispatch;
import com.traffic.signal.entity.SignalPlan;
import com.traffic.signal.entity.RoadSegment;
import com.traffic.signal.mapper.RoadSegmentMapper;
import com.traffic.signal.mapper.SignalDispatchMapper;
import com.traffic.signal.mapper.SignalPlanMapper;
import com.traffic.signal.service.SignalService;
import com.traffic.transit.entity.BusDispatch;
import com.traffic.transit.entity.BusLine;
import com.traffic.transit.entity.BusVehicle;
import com.traffic.transit.mapper.BusDispatchMapper;
import com.traffic.transit.mapper.BusLineMapper;
import com.traffic.transit.mapper.BusVehicleMapper;
import com.traffic.transit.service.TransitService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MonitorService {

    private static final String SNAPSHOT_KEY = "traffic:dashboard:snapshot";

    private final SignalService signalService;
    private final SignalPlanMapper signalPlanMapper;
    private final TrafficFlowMapper trafficFlowMapper;
    private final VehicleGpsMapper vehicleGpsMapper;
    private final RoadSegmentMapper roadSegmentMapper;
    private final CongestionMapper congestionMapper;
    private final SignalDispatchMapper signalDispatchMapper;
    private final BusLineMapper busLineMapper;
    private final BusVehicleMapper busVehicleMapper;
    private final BusDispatchMapper busDispatchMapper;
    private final AlertRuleMapper alertRuleMapper;
    private final AlertRecordMapper alertRecordMapper;
    private final TransitService transitService;
    private final AlertService alertService;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final DataSource dataSource;

    public List<IntersectionRealtimeVo> buildIntersectionRealtime() {
        List<Intersection> intersections = signalService.listIntersections();
        Map<Long, List<TrafficFlow>> flowMap = recentTrafficFlows(15).stream()
                .collect(Collectors.groupingBy(TrafficFlow::getIntersectionId));

        return intersections.stream().map(intersection -> {
            List<TrafficFlow> flows = flowMap.getOrDefault(intersection.getId(), List.of());
            IntersectionRealtimeVo item = new IntersectionRealtimeVo();
            item.setId(intersection.getId());
            item.setName(intersection.getName());
            item.setLng(intersection.getLng());
            item.setLat(intersection.getLat());
            item.setPhaseCount(intersection.getPhaseCount());

            int volume = flows.stream().mapToInt(flow -> flow.getVolume() == null ? 0 : flow.getVolume()).sum();
            item.setCurrentVolume(volume);
            item.setAvgSpeed(avg(flows.stream().map(TrafficFlow::getSpeed).toList()));
            item.setOccupancy(avg(flows.stream().map(TrafficFlow::getOccupancy).toList()));

            SignalPlan activePlan = signalPlanMapper.selectOne(new LambdaQueryWrapper<SignalPlan>()
                    .eq(SignalPlan::getIntersectionId, intersection.getId())
                    .eq(SignalPlan::getIsActive, 1)
                    .last("limit 1"));
            if (activePlan != null) {
                item.setSuggestedCycle(activePlan.getCycleLength());
                item.setSignalState(activePlan.getPlanType());
            }
            return item;
        }).toList();
    }

    public List<CongestionVo> refreshCongestions(List<IntersectionRealtimeVo> intersections) {
        Map<Long, IntersectionRealtimeVo> map = intersections.stream()
                .collect(Collectors.toMap(IntersectionRealtimeVo::getId, item -> item));
        List<CongestionVo> result = new ArrayList<>();
        for (RoadSegment segment : roadSegmentMapper.selectList(new LambdaQueryWrapper<RoadSegment>().orderByAsc(RoadSegment::getId))) {
            IntersectionRealtimeVo start = map.get(segment.getStartId());
            IntersectionRealtimeVo end = map.get(segment.getEndId());
            BigDecimal startSpeed = start == null || start.getAvgSpeed() == null ? BigDecimal.valueOf(35) : start.getAvgSpeed();
            BigDecimal endSpeed = end == null || end.getAvgSpeed() == null ? BigDecimal.valueOf(35) : end.getAvgSpeed();
            int startVolume = start == null || start.getCurrentVolume() == null ? 0 : start.getCurrentVolume();
            int endVolume = end == null || end.getCurrentVolume() == null ? 0 : end.getCurrentVolume();
            BigDecimal avgSpeed = startSpeed.add(endSpeed).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal avgVolume = BigDecimal.valueOf(startVolume + endVolume).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal index = avgVolume.divide(avgSpeed.max(BigDecimal.valueOf(5)), 2, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(4));
            String level = index.compareTo(BigDecimal.valueOf(15)) > 0 ? "SEVERE"
                    : index.compareTo(BigDecimal.valueOf(10)) > 0 ? "HIGH"
                    : index.compareTo(BigDecimal.valueOf(6)) > 0 ? "MEDIUM" : "LOW";

            Congestion congestion = new Congestion();
            congestion.setRoadSegmentId(segment.getId());
            congestion.setLevel(level);
            congestion.setIndexValue(index);
            congestion.setTimestamp(LocalDateTime.now());
            congestionMapper.insert(congestion);

            CongestionVo vo = new CongestionVo();
            vo.setRoadSegmentId(segment.getId());
            vo.setRoadSegmentName(segment.getName());
            vo.setLevel(level);
            vo.setIndexValue(index);
            result.add(vo);
        }
        return result.stream()
                .sorted(Comparator.comparing(CongestionVo::getIndexValue).reversed())
                .limit(5)
                .toList();
    }

    public DashboardSnapshotVo buildSnapshot(List<IntersectionRealtimeVo> intersections, List<CongestionVo> congestions) {
        List<TrafficFlow> recentFlows = recentTrafficFlows(20);
        List<BusVehicleRealtimeVo> buses = transitService.listRealtimeVehicles();
        List<AlertRecord> alerts = alertService.latestActive(8);
        List<SignalDispatch> signalDispatches = signalService.latestDispatches(8);
        List<BusDispatch> busDispatches = transitService.latestDispatches(8);

        DashboardSnapshotVo snapshot = new DashboardSnapshotVo();
        snapshot.setTotalFlow(intersections.stream().mapToInt(item -> item.getCurrentVolume() == null ? 0 : item.getCurrentVolume()).sum());
        snapshot.setAvgSpeed(avg(intersections.stream().map(IntersectionRealtimeVo::getAvgSpeed).toList()));
        snapshot.setActiveAlerts(alerts.size());
        snapshot.setOnlineBuses((int) buses.stream().filter(bus -> !"OFFLINE".equalsIgnoreCase(bus.getStatus())).count());
        snapshot.setFlowTrend(buildTrend(recentFlows));
        snapshot.setCongestionTop5(congestions);
        snapshot.setIntersections(intersections);
        snapshot.setBuses(buses);
        snapshot.setAlerts(alerts);
        snapshot.setSignalDispatches(signalDispatches);
        snapshot.setBusDispatches(busDispatches);
        return snapshot;
    }

    public void cacheSnapshot(DashboardSnapshotVo snapshot) {
        try {
            stringRedisTemplate.opsForValue().set(SNAPSHOT_KEY, objectMapper.writeValueAsString(snapshot));
        } catch (Exception ignored) {
        }
    }

    public DashboardSnapshotVo currentSnapshot() {
        String cached = readCachedSnapshot();
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, DashboardSnapshotVo.class);
            } catch (Exception ignored) {
            }
        }
        List<IntersectionRealtimeVo> intersections = buildIntersectionRealtime();
        signalService.applyWebsterSuggestions(intersections);
        return buildSnapshot(intersections, latestCongestions());
    }

    public MonitorDiagnosticsVo diagnostics() {
        LocalDateTime now = LocalDateTime.now();
        DashboardSnapshotVo snapshot = safeCurrentSnapshot();
        LocalDateTime lastTrafficFlowAt = latestTrafficFlowAt();
        LocalDateTime lastVehicleGpsAt = latestVehicleGpsAt();
        LocalDateTime lastAlertAt = latestAlertAt();
        LocalDateTime lastSignalDispatchAt = latestSignalDispatchAt();
        LocalDateTime lastBusDispatchAt = latestBusDispatchAt();

        boolean databaseReady = isDatabaseReady();
        boolean redisReady = isRedisReady();
        String cachedSnapshot = readCachedSnapshot();

        MonitorDiagnosticsVo diagnostics = new MonitorDiagnosticsVo();
        diagnostics.setGeneratedAt(now);
        diagnostics.setSnapshotCached(cachedSnapshot != null && !cachedSnapshot.isBlank());
        diagnostics.setTotalFlow(snapshot.getTotalFlow());
        diagnostics.setAvgSpeed(snapshot.getAvgSpeed());
        diagnostics.setActiveAlerts(snapshot.getActiveAlerts());
        diagnostics.setOnlineBuses(snapshot.getOnlineBuses());
        diagnostics.setIntersectionCount(safeCount(() -> signalService.listIntersections().stream().count()));
        diagnostics.setRoadSegmentCount(safeCount(() -> signalService.listRoadSegments().stream().count()));
        diagnostics.setSignalPlanCount(safeCount(() -> signalPlanMapper.selectCount(new LambdaQueryWrapper<SignalPlan>())));
        diagnostics.setBusLineCount(safeCount(() -> busLineMapper.selectCount(new LambdaQueryWrapper<BusLine>())));
        diagnostics.setBusVehicleCount(safeCount(() -> busVehicleMapper.selectCount(new LambdaQueryWrapper<BusVehicle>())));
        diagnostics.setAlertRuleCount(safeCount(() -> alertRuleMapper.selectCount(new LambdaQueryWrapper<AlertRule>())));
        diagnostics.setPendingAlertCount(safeCount(() -> alertRecordMapper.selectCount(new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getStatus, "PENDING"))));

        List<DiagnosticStatusVo> statuses = new ArrayList<>();
        statuses.add(infrastructureStatus(
                "database",
                "MySQL 数据库",
                databaseReady,
                "业务库连接正常，可读取基础台账与历史数据。",
                "数据库连接不可用，请检查 MySQL 服务和配置。"
        ));
        statuses.add(infrastructureStatus(
                "redis",
                "Redis 缓存",
                redisReady,
                "实时缓存可用，可支撑快照与推送。",
                "Redis 未响应，实时缓存和部分推送能力会受影响。"
        ));
        statuses.add(snapshotStatus(diagnostics.getSnapshotCached(), now));
        statuses.add(freshnessStatus("traffic-flow", "交通流接入", lastTrafficFlowAt, now, 3, 10));
        statuses.add(freshnessStatus("vehicle-gps", "车辆定位接入", lastVehicleGpsAt, now, 3, 10));
        statuses.add(freshnessStatus("signal-dispatch", "信号调度输出", lastSignalDispatchAt, now, 5, 15));
        statuses.add(freshnessStatus("bus-dispatch", "公交调度输出", lastBusDispatchAt, now, 5, 15));
        statuses.add(alertStatus(diagnostics.getPendingAlertCount(), lastAlertAt));

        diagnostics.setOverallLevel(overallLevel(statuses));
        diagnostics.setHealthyCount((int) statuses.stream().filter(item -> "HEALTHY".equals(item.getLevel())).count());
        diagnostics.setWarnCount((int) statuses.stream().filter(item -> "WARN".equals(item.getLevel())).count());
        diagnostics.setErrorCount((int) statuses.stream().filter(item -> "ERROR".equals(item.getLevel())).count());
        diagnostics.setRecommendedActions(recommendedActions(statuses));
        diagnostics.setStatuses(statuses);
        return diagnostics;
    }

    public List<Intersection> listIntersectionOptions() {
        return signalService.listIntersections();
    }

    public List<RoadSegment> listRoadSegmentOptions() {
        return signalService.listRoadSegments();
    }

    public PageResponse<TrafficFlowHistoryVo> pageTrafficHistory(TrafficHistoryQuery query) {
        Page<TrafficFlow> page = trafficFlowMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), trafficHistoryWrapper(query));
        Map<Long, String> intersectionMap = listIntersectionOptions().stream()
                .collect(Collectors.toMap(Intersection::getId, Intersection::getName));
        List<TrafficFlowHistoryVo> records = page.getRecords().stream().map(item -> {
            TrafficFlowHistoryVo vo = new TrafficFlowHistoryVo();
            vo.setId(item.getId());
            vo.setIntersectionId(item.getIntersectionId());
            vo.setIntersectionName(intersectionMap.getOrDefault(item.getIntersectionId(), "-"));
            vo.setDirection(item.getDirection());
            vo.setVolume(item.getVolume());
            vo.setSpeed(item.getSpeed());
            vo.setOccupancy(item.getOccupancy());
            vo.setTimestamp(item.getTimestamp());
            return vo;
        }).toList();
        return PageResponse.of(page, records);
    }

    public PageResponse<CongestionHistoryItemVo> pageCongestionHistory(CongestionHistoryQuery query) {
        Page<Congestion> page = congestionMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), congestionHistoryWrapper(query));
        Map<Long, String> roadMap = listRoadSegmentOptions().stream()
                .collect(Collectors.toMap(RoadSegment::getId, RoadSegment::getName));
        List<CongestionHistoryItemVo> records = page.getRecords().stream().map(item -> {
            CongestionHistoryItemVo vo = new CongestionHistoryItemVo();
            vo.setId(item.getId());
            vo.setRoadSegmentId(item.getRoadSegmentId());
            vo.setRoadSegmentName(roadMap.getOrDefault(item.getRoadSegmentId(), "-"));
            vo.setLevel(item.getLevel());
            vo.setIndexValue(item.getIndexValue());
            vo.setTimestamp(item.getTimestamp());
            return vo;
        }).toList();
        return PageResponse.of(page, records);
    }

    public byte[] exportTrafficHistory(TrafficHistoryQuery query) {
        Map<Long, String> intersectionMap = listIntersectionOptions().stream()
                .collect(Collectors.toMap(Intersection::getId, Intersection::getName));
        List<TrafficFlow> records = trafficFlowMapper.selectList(trafficHistoryWrapper(query).last("limit 2000"));
        StringBuilder builder = new StringBuilder();
        builder.append("路口ID,路口名称,方向,流量,速度,占有率,采样时间\r\n");
        for (TrafficFlow item : records) {
            builder.append(csv(item.getIntersectionId())).append(',')
                    .append(csv(intersectionMap.getOrDefault(item.getIntersectionId(), "-"))).append(',')
                    .append(csv(item.getDirection())).append(',')
                    .append(csv(item.getVolume())).append(',')
                    .append(csv(item.getSpeed())).append(',')
                    .append(csv(item.getOccupancy())).append(',')
                    .append(csv(item.getTimestamp())).append("\r\n");
        }
        return ("\uFEFF" + builder).getBytes(StandardCharsets.UTF_8);
    }

    public String trafficHistoryFilename() {
        return "traffic-history-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";
    }

    public List<CongestionVo> latestCongestions() {
        Map<Long, String> segmentNames = roadSegmentMapper.selectList(new LambdaQueryWrapper<RoadSegment>())
                .stream()
                .collect(Collectors.toMap(RoadSegment::getId, RoadSegment::getName));
        Map<Long, Congestion> latestBySegment = new LinkedHashMap<>();
        for (Congestion item : congestionMapper.selectList(new LambdaQueryWrapper<Congestion>()
                .orderByDesc(Congestion::getTimestamp)
                .last("limit 20"))) {
            latestBySegment.putIfAbsent(item.getRoadSegmentId(), item);
        }
        return latestBySegment.values().stream()
                .map(item -> {
                    CongestionVo vo = new CongestionVo();
                    vo.setRoadSegmentId(item.getRoadSegmentId());
                    vo.setRoadSegmentName(segmentNames.getOrDefault(item.getRoadSegmentId(), "-"));
                    vo.setLevel(item.getLevel());
                    vo.setIndexValue(item.getIndexValue());
                    return vo;
                })
                .sorted(Comparator.comparing(CongestionVo::getIndexValue).reversed())
                .limit(5)
                .toList();
    }

    private List<TrafficFlow> recentTrafficFlows(int minutes) {
        return trafficFlowMapper.selectList(new LambdaQueryWrapper<TrafficFlow>()
                .ge(TrafficFlow::getTimestamp, LocalDateTime.now().minusMinutes(minutes))
                .orderByDesc(TrafficFlow::getTimestamp));
    }

    private LambdaQueryWrapper<TrafficFlow> trafficHistoryWrapper(TrafficHistoryQuery query) {
        LambdaQueryWrapper<TrafficFlow> wrapper = new LambdaQueryWrapper<>();
        if (query.getIntersectionId() != null) {
            wrapper.eq(TrafficFlow::getIntersectionId, query.getIntersectionId());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(TrafficFlow::getTimestamp, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(TrafficFlow::getTimestamp, query.getEndTime());
        }
        wrapper.orderByDesc(TrafficFlow::getTimestamp);
        return wrapper;
    }

    private LambdaQueryWrapper<Congestion> congestionHistoryWrapper(CongestionHistoryQuery query) {
        LambdaQueryWrapper<Congestion> wrapper = new LambdaQueryWrapper<>();
        if (query.getRoadSegmentId() != null) {
            wrapper.eq(Congestion::getRoadSegmentId, query.getRoadSegmentId());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(Congestion::getTimestamp, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(Congestion::getTimestamp, query.getEndTime());
        }
        wrapper.orderByDesc(Congestion::getTimestamp);
        return wrapper;
    }

    private DiagnosticStatusVo infrastructureStatus(String key, String label, boolean healthy, String okDetail, String errorDetail) {
        DiagnosticStatusVo status = new DiagnosticStatusVo();
        status.setKey(key);
        status.setLabel(label);
        status.setLevel(healthy ? "HEALTHY" : "ERROR");
        status.setDetail(healthy ? okDetail : errorDetail);
        status.setUpdatedAt(LocalDateTime.now());
        return status;
    }

    private DiagnosticStatusVo snapshotStatus(Boolean cached, LocalDateTime generatedAt) {
        DiagnosticStatusVo status = new DiagnosticStatusVo();
        status.setKey("dashboard-cache");
        status.setLabel("大屏快照缓存");
        status.setUpdatedAt(generatedAt);
        if (Boolean.TRUE.equals(cached)) {
            status.setLevel("HEALTHY");
            status.setDetail("Redis 中存在大屏快照，首页与大屏可快速读取。");
        } else {
            status.setLevel("WARN");
            status.setDetail("快照暂未缓存，系统会在下一次定时聚合后自动补齐。");
        }
        return status;
    }

    private DiagnosticStatusVo freshnessStatus(String key, String label, LocalDateTime updatedAt, LocalDateTime now,
                                               long healthyMinutes, long warnMinutes) {
        DiagnosticStatusVo status = new DiagnosticStatusVo();
        status.setKey(key);
        status.setLabel(label);
        status.setUpdatedAt(updatedAt);
        if (updatedAt == null) {
            status.setLevel("ERROR");
            status.setDetail("尚未检测到最近数据，建议检查接入链路或模拟器。");
            return status;
        }

        long ageMinutes = Math.max(0, Duration.between(updatedAt, now).toMinutes());
        if (ageMinutes <= healthyMinutes) {
            status.setLevel("HEALTHY");
            status.setDetail("最近 " + ageMinutes + " 分钟内有更新，数据新鲜度正常。");
            return status;
        }
        if (ageMinutes <= warnMinutes) {
            status.setLevel("WARN");
            status.setDetail("距今约 " + ageMinutes + " 分钟未更新，建议关注接入节奏。");
            return status;
        }
        status.setLevel("ERROR");
        status.setDetail("超过 " + ageMinutes + " 分钟未更新，建议优先检查接入服务。");
        return status;
    }

    private DiagnosticStatusVo alertStatus(Long pendingAlertCount, LocalDateTime lastAlertAt) {
        DiagnosticStatusVo status = new DiagnosticStatusVo();
        status.setKey("alert-center");
        status.setLabel("预警处置中心");
        status.setUpdatedAt(lastAlertAt);
        long pending = pendingAlertCount == null ? 0 : pendingAlertCount;
        if (pending == 0) {
            status.setLevel("HEALTHY");
            status.setDetail("当前没有待处置预警，事件处置链路平稳。");
            return status;
        }
        if (pending <= 3) {
            status.setLevel("WARN");
            status.setDetail("当前有 " + pending + " 条待处置预警，建议尽快完成闭环。");
            return status;
        }
        status.setLevel("ERROR");
        status.setDetail("当前积压 " + pending + " 条待处置预警，联动处置压力较高。");
        return status;
    }

    private DashboardSnapshotVo safeCurrentSnapshot() {
        try {
            return currentSnapshot();
        } catch (Exception ignored) {
            DashboardSnapshotVo snapshot = new DashboardSnapshotVo();
            snapshot.setTotalFlow(0);
            snapshot.setAvgSpeed(BigDecimal.ZERO);
            snapshot.setActiveAlerts(0);
            snapshot.setOnlineBuses(0);
            snapshot.setFlowTrend(List.of());
            snapshot.setCongestionTop5(List.of());
            snapshot.setIntersections(List.of());
            snapshot.setBuses(List.of());
            snapshot.setAlerts(List.of());
            snapshot.setSignalDispatches(List.of());
            snapshot.setBusDispatches(List.of());
            return snapshot;
        }
    }

    private String overallLevel(List<DiagnosticStatusVo> statuses) {
        if (statuses.stream().anyMatch(item -> "ERROR".equals(item.getLevel()))) {
            return "ERROR";
        }
        if (statuses.stream().anyMatch(item -> "WARN".equals(item.getLevel()))) {
            return "WARN";
        }
        return "HEALTHY";
    }

    private List<String> recommendedActions(List<DiagnosticStatusVo> statuses) {
        List<String> actions = new ArrayList<>();
        for (DiagnosticStatusVo item : statuses) {
            if ("HEALTHY".equals(item.getLevel())) {
                continue;
            }
            switch (item.getKey()) {
                case "database" -> actions.add("检查 MySQL 服务、库连接和 traffic_dispatch 初始化脚本是否正常。");
                case "redis" -> actions.add("确认 Redis 已启动，并核对 application.yml 中的主机、端口和密码配置。");
                case "dashboard-cache" -> actions.add("等待下一轮聚合生成大屏快照，或先进入系统总览触发读取链路。");
                case "traffic-flow" -> actions.add("启动交通流模拟器或检查 /api/data/traffic-flow 接口是否持续收到数据。");
                case "vehicle-gps" -> actions.add("启动车辆定位模拟器，确认公交 GPS 数据能持续写入后端。");
                case "signal-dispatch" -> actions.add("进入信号调度页检查路口和信号方案，确认定时任务能产出配时建议。");
                case "bus-dispatch" -> actions.add("进入公交调度页检查线路和车辆状态，确认发车建议正常生成。");
                case "alert-center" -> actions.add("进入预警中心处理积压告警，必要时调整预警阈值和处置规则。");
                default -> {
                }
            }
        }
        if (actions.isEmpty()) {
            actions.add("当前链路整体稳定，可直接演示系统总览、信号调度、公交调度和预警闭环。");
        }
        return actions.stream().distinct().limit(4).toList();
    }

    private Long safeCount(Supplier<Long> supplier) {
        try {
            Long value = supplier.get();
            return value == null ? 0L : value;
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private boolean isDatabaseReady() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean isRedisReady() {
        try {
            String pong = stringRedisTemplate.execute((RedisCallback<String>) connection -> connection.ping());
            return pong != null && "PONG".equalsIgnoreCase(pong);
        } catch (Exception ignored) {
            return false;
        }
    }

    private String readCachedSnapshot() {
        try {
            return stringRedisTemplate.opsForValue().get(SNAPSHOT_KEY);
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDateTime latestTrafficFlowAt() {
        try {
            TrafficFlow item = trafficFlowMapper.selectOne(new LambdaQueryWrapper<TrafficFlow>()
                    .orderByDesc(TrafficFlow::getTimestamp)
                    .last("limit 1"));
            return item == null ? null : item.getTimestamp();
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDateTime latestVehicleGpsAt() {
        try {
            VehicleGps item = vehicleGpsMapper.selectOne(new LambdaQueryWrapper<VehicleGps>()
                    .orderByDesc(VehicleGps::getTimestamp)
                    .last("limit 1"));
            return item == null ? null : item.getTimestamp();
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDateTime latestAlertAt() {
        try {
            AlertRecord item = alertRecordMapper.selectOne(new LambdaQueryWrapper<AlertRecord>()
                    .orderByDesc(AlertRecord::getCreatedAt)
                    .last("limit 1"));
            return item == null ? null : item.getCreatedAt();
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDateTime latestSignalDispatchAt() {
        try {
            SignalDispatch item = signalDispatchMapper.selectOne(new LambdaQueryWrapper<SignalDispatch>()
                    .orderByDesc(SignalDispatch::getUpdatedAt)
                    .orderByDesc(SignalDispatch::getCreatedAt)
                    .last("limit 1"));
            return item == null ? null : (item.getUpdatedAt() == null ? item.getCreatedAt() : item.getUpdatedAt());
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDateTime latestBusDispatchAt() {
        try {
            BusDispatch item = busDispatchMapper.selectOne(new LambdaQueryWrapper<BusDispatch>()
                    .orderByDesc(BusDispatch::getUpdatedAt)
                    .orderByDesc(BusDispatch::getCreatedAt)
                    .last("limit 1"));
            return item == null ? null : (item.getUpdatedAt() == null ? item.getCreatedAt() : item.getUpdatedAt());
        } catch (Exception ignored) {
            return null;
        }
    }

    private List<TrendPointVo> buildTrend(List<TrafficFlow> flows) {
        Map<String, Integer> buckets = new LinkedHashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        flows.stream()
                .sorted(Comparator.comparing(TrafficFlow::getTimestamp))
                .forEach(flow -> {
                    String label = flow.getTimestamp().format(formatter);
                    buckets.merge(label, flow.getVolume(), Integer::sum);
                });
        return buckets.entrySet().stream()
                .skip(Math.max(0, buckets.size() - 8))
                .map(entry -> new TrendPointVo(entry.getKey(), entry.getValue()))
                .toList();
    }

    private BigDecimal avg(List<BigDecimal> values) {
        List<BigDecimal> valid = values.stream().filter(value -> value != null).toList();
        if (valid.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = valid.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(valid.size()), 2, RoundingMode.HALF_UP);
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }
}
