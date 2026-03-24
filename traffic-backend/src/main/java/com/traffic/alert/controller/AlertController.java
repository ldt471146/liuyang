package com.traffic.alert.controller;

import com.traffic.alert.dto.AlertHandleRequest;
import com.traffic.alert.dto.AlertRuleUpsertRequest;
import com.traffic.alert.entity.AlertRecord;
import com.traffic.alert.entity.AlertRule;
import com.traffic.alert.service.AlertService;
import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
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
@RequestMapping("/api/alert")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/rules")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ApiResponse<PageResponse<AlertRule>> rules(@Valid PageQuery query) {
        return ApiResponse.success(alertService.pageRules(query));
    }

    @PostMapping("/rules")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ApiResponse<Void> createRule(@Valid @RequestBody AlertRuleUpsertRequest request) {
        alertService.createRule(request);
        return ApiResponse.success();
    }

    @PutMapping("/rules/{id}")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ApiResponse<Void> updateRule(@PathVariable Long id, @Valid @RequestBody AlertRuleUpsertRequest request) {
        alertService.updateRule(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/rules/{id}")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ApiResponse<Void> deleteRule(@PathVariable Long id) {
        alertService.deleteRule(id);
        return ApiResponse.success();
    }

    @GetMapping("/records")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ApiResponse<PageResponse<AlertRecord>> records(@Valid PageQuery query) {
        return ApiResponse.success(alertService.pageRecords(query));
    }

    @PutMapping("/records/{id}/handle")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ApiResponse<Void> handle(@PathVariable Long id, @Valid @RequestBody AlertHandleRequest request) {
        alertService.handleRecord(id, request);
        return ApiResponse.success();
    }
}
