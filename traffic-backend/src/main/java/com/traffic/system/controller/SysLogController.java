package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.system.service.SysLogService;
import com.traffic.system.vo.SysLogPageItem;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/system/logs")
@RequiredArgsConstructor
public class SysLogController {

    private final SysLogService sysLogService;

    @GetMapping
    @PreAuthorize("hasAuthority('system:history:view')")
    public ApiResponse<PageResponse<SysLogPageItem>> page(@Valid PageQuery query) {
        return ApiResponse.success(sysLogService.page(query));
    }
}
