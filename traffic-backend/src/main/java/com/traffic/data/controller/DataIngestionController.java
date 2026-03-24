package com.traffic.data.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.data.dto.TrafficFlowIngestRequest;
import com.traffic.data.dto.VehicleGpsIngestRequest;
import com.traffic.data.service.DataIngestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/data")
@RequiredArgsConstructor
public class DataIngestionController {

    private final DataIngestionService dataIngestionService;

    @PostMapping("/traffic-flow")
    public ApiResponse<Void> ingestTrafficFlow(@Valid @RequestBody TrafficFlowIngestRequest request) {
        dataIngestionService.ingestTrafficFlow(request);
        return ApiResponse.success();
    }

    @PostMapping("/vehicle-gps")
    public ApiResponse<Void> ingestVehicleGps(@Valid @RequestBody VehicleGpsIngestRequest request) {
        dataIngestionService.ingestVehicleGps(request);
        return ApiResponse.success();
    }
}
