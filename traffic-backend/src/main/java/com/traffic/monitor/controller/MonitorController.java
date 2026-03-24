package com.traffic.monitor.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageResponse;
import com.traffic.monitor.dto.CongestionHistoryQuery;
import com.traffic.monitor.dto.TrafficHistoryQuery;
import com.traffic.monitor.service.MonitorService;
import com.traffic.monitor.vo.CongestionHistoryItemVo;
import com.traffic.monitor.vo.DashboardSnapshotVo;
import com.traffic.monitor.vo.MonitorDiagnosticsVo;
import com.traffic.monitor.vo.TrafficFlowHistoryVo;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.entity.RoadSegment;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/monitor")
@RequiredArgsConstructor
public class MonitorController {

    private final MonitorService monitorService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public ApiResponse<DashboardSnapshotVo> dashboard() {
        return ApiResponse.success(monitorService.currentSnapshot());
    }

    @GetMapping("/diagnostics")
    @PreAuthorize("hasAuthority('system:history:view')")
    public ApiResponse<MonitorDiagnosticsVo> diagnostics() {
        return ApiResponse.success(monitorService.diagnostics());
    }

    @GetMapping("/traffic-history")
    @PreAuthorize("hasAuthority('system:history:view')")
    public ApiResponse<PageResponse<TrafficFlowHistoryVo>> trafficHistory(TrafficHistoryQuery query) {
        return ApiResponse.success(monitorService.pageTrafficHistory(query));
    }

    @GetMapping("/traffic-history/export")
    @PreAuthorize("hasAuthority('system:history:view')")
    public ResponseEntity<byte[]> exportTrafficHistory(TrafficHistoryQuery query) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(monitorService.trafficHistoryFilename())
                        .build()
                        .toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(monitorService.exportTrafficHistory(query));
    }

    @GetMapping("/congestion-history")
    @PreAuthorize("hasAuthority('system:history:view')")
    public ApiResponse<PageResponse<CongestionHistoryItemVo>> congestionHistory(CongestionHistoryQuery query) {
        return ApiResponse.success(monitorService.pageCongestionHistory(query));
    }

    @GetMapping("/intersections")
    @PreAuthorize("hasAuthority('system:history:view')")
    public ApiResponse<List<Intersection>> intersections() {
        return ApiResponse.success(monitorService.listIntersectionOptions());
    }

    @GetMapping("/road-segments")
    @PreAuthorize("hasAuthority('system:history:view')")
    public ApiResponse<List<RoadSegment>> roadSegments() {
        return ApiResponse.success(monitorService.listRoadSegmentOptions());
    }
}
