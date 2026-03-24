package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.system.dto.ConfigUpsertRequest;
import com.traffic.system.entity.SysConfig;
import com.traffic.system.service.SysConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/system/configs")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    @GetMapping
    @PreAuthorize("hasAuthority('system:config:manage')")
    public ApiResponse<PageResponse<SysConfig>> page(@Valid PageQuery query) {
        return ApiResponse.success(sysConfigService.page(query));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:config:manage')")
    public ApiResponse<Void> create(@Valid @RequestBody ConfigUpsertRequest request) {
        sysConfigService.create(request);
        return ApiResponse.success();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:config:manage')")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody ConfigUpsertRequest request) {
        sysConfigService.update(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:config:manage')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sysConfigService.delete(id);
        return ApiResponse.success();
    }
}
