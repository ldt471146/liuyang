package com.traffic.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RecentLogVo {

    private Long id;
    private String action;
    private String operator;
    private String ip;
    private LocalDateTime createdAt;
}
