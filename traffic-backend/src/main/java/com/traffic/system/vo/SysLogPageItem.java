package com.traffic.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysLogPageItem {

    private Long id;
    private Long userId;
    private String username;
    private String action;
    private String ip;
    private LocalDateTime createdAt;
}
