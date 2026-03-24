package com.traffic.monitor.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CongestionHistoryItemVo {

    private Long id;
    private Long roadSegmentId;
    private String roadSegmentName;
    private String level;
    private BigDecimal indexValue;
    private LocalDateTime timestamp;
}
