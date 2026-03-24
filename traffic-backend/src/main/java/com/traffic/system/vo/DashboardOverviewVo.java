package com.traffic.system.vo;

import lombok.Data;

import java.util.List;

@Data
public class DashboardOverviewVo {

    private long userCount;
    private long roleCount;
    private long menuCount;
    private List<RecentLogVo> recentLogs;
}
