package com.traffic.transit.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.transit.dto.BusLineUpsertRequest;
import com.traffic.transit.dto.BusVehicleUpsertRequest;
import com.traffic.transit.entity.BusDispatch;
import com.traffic.transit.entity.BusLine;
import com.traffic.transit.entity.BusVehicle;
import com.traffic.transit.service.TransitService;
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
@RequestMapping("/api/transit")
@RequiredArgsConstructor
public class TransitController {

    private final TransitService transitService;

    @GetMapping("/lines")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<PageResponse<BusLine>> lines(@Valid PageQuery query) {
        return ApiResponse.success(transitService.pageLines(query));
    }

    @PostMapping("/lines")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<Void> createLine(@Valid @RequestBody BusLineUpsertRequest request) {
        transitService.createLine(request);
        return ApiResponse.success();
    }

    @PutMapping("/lines/{id}")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<Void> updateLine(@PathVariable Long id, @Valid @RequestBody BusLineUpsertRequest request) {
        transitService.updateLine(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/lines/{id}")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<Void> deleteLine(@PathVariable Long id) {
        transitService.deleteLine(id);
        return ApiResponse.success();
    }

    @GetMapping("/vehicles")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<PageResponse<BusVehicle>> vehicles(@Valid PageQuery query) {
        return ApiResponse.success(transitService.pageVehicles(query));
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<Void> createVehicle(@Valid @RequestBody BusVehicleUpsertRequest request) {
        transitService.createVehicle(request);
        return ApiResponse.success();
    }

    @PutMapping("/vehicles/{id}")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<Void> updateVehicle(@PathVariable Long id, @Valid @RequestBody BusVehicleUpsertRequest request) {
        transitService.updateVehicle(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/vehicles/{id}")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<Void> deleteVehicle(@PathVariable Long id) {
        transitService.deleteVehicle(id);
        return ApiResponse.success();
    }

    @GetMapping("/dispatches")
    @PreAuthorize("hasAuthority('transit:manage')")
    public ApiResponse<List<BusDispatch>> dispatches() {
        return ApiResponse.success(transitService.latestDispatches(20));
    }
}
