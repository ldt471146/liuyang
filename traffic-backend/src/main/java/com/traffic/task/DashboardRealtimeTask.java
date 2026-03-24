package com.traffic.task;

import com.traffic.monitor.service.MonitorService;
import com.traffic.monitor.vo.CongestionVo;
import com.traffic.monitor.vo.DashboardSnapshotVo;
import com.traffic.monitor.vo.IntersectionRealtimeVo;
import com.traffic.signal.service.SignalService;
import com.traffic.transit.service.TransitService;
import com.traffic.websocket.RealtimePushService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DashboardRealtimeTask {

    private final MonitorService monitorService;
    private final SignalService signalService;
    private final TransitService transitService;
    private final RealtimePushService realtimePushService;

    @Scheduled(initialDelay = 3000, fixedRate = 5000)
    public void publishSnapshot() {
        List<IntersectionRealtimeVo> intersections = monitorService.buildIntersectionRealtime();
        signalService.applyWebsterSuggestions(intersections);
        List<CongestionVo> congestions = monitorService.refreshCongestions(intersections);
        transitService.applyDispatchSuggestions(congestions);
        DashboardSnapshotVo snapshot = monitorService.buildSnapshot(intersections, congestions);
        monitorService.cacheSnapshot(snapshot);
        realtimePushService.pushDashboard(snapshot);
    }
}
