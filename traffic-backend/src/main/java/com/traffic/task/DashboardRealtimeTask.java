package com.traffic.task;

import com.traffic.monitor.service.MonitorService;
import com.traffic.monitor.vo.CongestionVo;
import com.traffic.monitor.vo.DashboardSnapshotVo;
import com.traffic.monitor.vo.IntersectionRealtimeVo;
import com.traffic.data.dto.TrafficFlowIngestRequest;
import com.traffic.data.dto.VehicleGpsIngestRequest;
import com.traffic.data.service.DataIngestionService;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.mapper.IntersectionMapper;
import com.traffic.transit.entity.BusVehicle;
import com.traffic.transit.mapper.BusVehicleMapper;
import com.traffic.signal.service.SignalService;
import com.traffic.transit.service.TransitService;
import com.traffic.websocket.RealtimePushService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DashboardRealtimeTask {

    private static final String[] DEMO_DIRECTIONS = {"NORTH", "EAST", "SOUTH", "WEST"};

    private final MonitorService monitorService;
    private final SignalService signalService;
    private final TransitService transitService;
    private final RealtimePushService realtimePushService;
    private final DataIngestionService dataIngestionService;
    private final IntersectionMapper intersectionMapper;
    private final BusVehicleMapper busVehicleMapper;

    private long demoTick = 0L;

    @Scheduled(initialDelay = 3000, fixedRate = 5000)
    public void publishSnapshot() {
        generateDemoData();
        List<IntersectionRealtimeVo> intersections = monitorService.buildIntersectionRealtime();
        signalService.applyWebsterSuggestions(intersections);
        List<CongestionVo> congestions = monitorService.refreshCongestions(intersections);
        transitService.applyDispatchSuggestions(congestions);
        DashboardSnapshotVo snapshot = monitorService.buildSnapshot(intersections, congestions);
        monitorService.cacheSnapshot(snapshot);
        realtimePushService.pushDashboard(snapshot);
    }

    private void generateDemoData() {
        long currentTick = ++demoTick;
        var intersections = intersectionMapper.selectList(null);
        for (Intersection intersection : intersections) {
            for (int directionIndex = 0; directionIndex < DEMO_DIRECTIONS.length; directionIndex++) {
                dataIngestionService.ingestTrafficFlow(buildTrafficFlow(intersection, currentTick, directionIndex));
            }
        }
        var vehicles = busVehicleMapper.selectList(null);
        for (BusVehicle vehicle : vehicles) {
            dataIngestionService.ingestVehicleGps(buildVehicleGps(vehicle, currentTick));
        }
    }

    private TrafficFlowIngestRequest buildTrafficFlow(Intersection intersection, long tick, int directionIndex) {
        double wave = (Math.sin((tick + intersection.getId() + directionIndex) * 0.65D) + 1D) / 2D;
        int phaseCount = intersection.getPhaseCount() == null ? 4 : intersection.getPhaseCount();
        int volume = 95 + (int) Math.round(wave * 130D) + Math.max(0, phaseCount - 4) * 12 + directionIndex * 6;
        double speed = Math.max(14D, 41D - volume * 0.08D);
        double occupancy = Math.min(88D, 24D + volume * 0.18D + directionIndex * 2D);

        TrafficFlowIngestRequest request = new TrafficFlowIngestRequest();
        request.setIntersectionId(intersection.getId());
        request.setDirection(DEMO_DIRECTIONS[directionIndex]);
        request.setVolume(volume);
        request.setSpeed(scale(speed));
        request.setOccupancy(scale(occupancy));
        return request;
    }

    private VehicleGpsIngestRequest buildVehicleGps(BusVehicle vehicle, long tick) {
        long vehicleId = vehicle.getId() == null ? 0L : vehicle.getId();
        double angle = Math.toRadians((tick * 24D + vehicleId * 45D) % 360D);
        double baseLng = vehicle.getLng() == null ? 121.470000D + vehicleId * 0.008D : vehicle.getLng().doubleValue();
        double baseLat = vehicle.getLat() == null ? 31.228000D + vehicleId * 0.004D : vehicle.getLat().doubleValue();
        double lng = baseLng + Math.cos(angle) * 0.00075D;
        double lat = baseLat + Math.sin(angle) * 0.00055D;
        double speedBase = vehicle.getSpeed() == null ? 20D : vehicle.getSpeed().doubleValue();
        double speed = Math.max(12D, Math.min(38D, speedBase + Math.sin(angle + vehicleId) * 4D));
        double heading = (Math.toDegrees(angle) + 90D) % 360D;

        VehicleGpsIngestRequest request = new VehicleGpsIngestRequest();
        request.setVehicleId(vehicle.getId());
        request.setLng(scale(lng, 6));
        request.setLat(scale(lat, 6));
        request.setSpeed(scale(speed));
        request.setHeading(scale(heading));
        return request;
    }

    private BigDecimal scale(double value) {
        return scale(value, 2);
    }

    private BigDecimal scale(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
