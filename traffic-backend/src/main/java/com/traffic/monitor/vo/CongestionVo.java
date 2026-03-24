package com.traffic.monitor.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CongestionVo {

    private Long roadSegmentId;
    private String roadSegmentName;
    private String level;
    private BigDecimal indexValue;
}
