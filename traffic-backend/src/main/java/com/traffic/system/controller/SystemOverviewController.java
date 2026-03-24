package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.system.service.OverviewService;
import com.traffic.system.vo.DashboardOverviewVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/overview")
@RequiredArgsConstructor
public class SystemOverviewController {

    private final OverviewService overviewService;

    @GetMapping
    @PreAuthorize("hasAuthority('dashboard:view')")
    public ApiResponse<DashboardOverviewVo> overview() {
        return ApiResponse.success(overviewService.overview());
    }
}
