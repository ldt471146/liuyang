package com.traffic.monitor.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TrafficFlowHistoryVo {

    private Long id;
    private Long intersectionId;
    private String intersectionName;
    private String direction;
    private Integer volume;
    private BigDecimal speed;
    private BigDecimal occupancy;
    private LocalDateTime timestamp;
}
