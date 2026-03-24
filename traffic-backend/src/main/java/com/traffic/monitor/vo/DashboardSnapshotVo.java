package com.traffic.monitor.vo;

import com.traffic.alert.entity.AlertRecord;
import com.traffic.signal.entity.SignalDispatch;
import com.traffic.transit.entity.BusDispatch;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class DashboardSnapshotVo {

    private Integer totalFlow;
    private BigDecimal avgSpeed;
    private Integer activeAlerts;
    private Integer onlineBuses;
    private List<TrendPointVo> flowTrend;
    private List<CongestionVo> congestionTop5;
    private List<IntersectionRealtimeVo> intersections;
    private List<BusVehicleRealtimeVo> buses;
    private List<AlertRecord> alerts;
    private List<SignalDispatch> signalDispatches;
    private List<BusDispatch> busDispatches;
}
