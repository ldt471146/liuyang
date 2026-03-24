package com.traffic.monitor.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class IntersectionRealtimeVo {

    private Long id;
    private String name;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer phaseCount;
    private Integer currentVolume;
    private BigDecimal avgSpeed;
    private BigDecimal occupancy;
    private Integer suggestedCycle;
    private String signalState;
}
