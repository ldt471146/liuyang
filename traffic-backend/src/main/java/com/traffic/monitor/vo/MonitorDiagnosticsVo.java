package com.traffic.monitor.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class MonitorDiagnosticsVo {

    private LocalDateTime generatedAt;
    private Boolean snapshotCached;

    private Integer totalFlow;
    private BigDecimal avgSpeed;
    private Integer activeAlerts;
    private Integer onlineBuses;

    private String overallLevel;
    private Integer healthyCount;
    private Integer warnCount;
    private Integer errorCount;

    private Long intersectionCount;
    private Long roadSegmentCount;
    private Long signalPlanCount;
    private Long busLineCount;
    private Long busVehicleCount;
    private Long alertRuleCount;
    private Long pendingAlertCount;

    private List<String> recommendedActions;
    private List<DiagnosticStatusVo> statuses;
}
