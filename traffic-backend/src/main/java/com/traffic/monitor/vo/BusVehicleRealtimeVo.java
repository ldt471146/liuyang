package com.traffic.monitor.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BusVehicleRealtimeVo {

    private Long id;
    private String plateNo;
    private Long lineId;
    private String lineName;
    private String status;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal speed;
}
