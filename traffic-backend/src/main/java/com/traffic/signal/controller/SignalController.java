package com.traffic.signal.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.signal.dto.IntersectionUpsertRequest;
import com.traffic.signal.dto.SignalPlanUpsertRequest;
import com.traffic.signal.entity.Intersection;
import com.traffic.signal.entity.SignalPlan;
import com.traffic.signal.service.SignalService;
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

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/signal")
@RequiredArgsConstructor
public class SignalController {

    private final SignalService signalService;

    @GetMapping("/intersections")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<PageResponse<Intersection>> intersections(@Valid PageQuery query) {
        return ApiResponse.success(signalService.pageIntersections(query));
    }

    @PostMapping("/intersections")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<Void> createIntersection(@Valid @RequestBody IntersectionUpsertRequest request) {
        signalService.createIntersection(request);
        return ApiResponse.success();
    }

    @PutMapping("/intersections/{id}")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<Void> updateIntersection(@PathVariable Long id, @Valid @RequestBody IntersectionUpsertRequest request) {
        signalService.updateIntersection(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/intersections/{id}")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<Void> deleteIntersection(@PathVariable Long id) {
        signalService.deleteIntersection(id);
        return ApiResponse.success();
    }

    @GetMapping("/plans")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<List<SignalPlan>> plans() {
        return ApiResponse.success(signalService.listPlans());
    }

    @PostMapping("/plans")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<Void> createPlan(@Valid @RequestBody SignalPlanUpsertRequest request) {
        signalService.createPlan(request);
        return ApiResponse.success();
    }

    @PutMapping("/plans/{id}")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<Void> updatePlan(@PathVariable Long id, @Valid @RequestBody SignalPlanUpsertRequest request) {
        signalService.updatePlan(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/plans/{id}")
    @PreAuthorize("hasAuthority('signal:manage')")
    public ApiResponse<Void> deletePlan(@PathVariable Long id) {
        signalService.deletePlan(id);
        return ApiResponse.success();
    }
}
