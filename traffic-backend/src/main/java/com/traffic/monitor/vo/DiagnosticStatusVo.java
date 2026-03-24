package com.traffic.monitor.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DiagnosticStatusVo {

    private String key;
    private String label;
    private String level;
    private String detail;
    private LocalDateTime updatedAt;
}
