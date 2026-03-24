package com.traffic.data.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class VehicleGpsIngestRequest {

    @NotNull(message = "车辆不能为空")
    private Long vehicleId;

    @NotNull(message = "经度不能为空")
    private BigDecimal lng;

    @NotNull(message = "纬度不能为空")
    private BigDecimal lat;

    private BigDecimal speed;
    private BigDecimal heading;
    private LocalDateTime timestamp;
}
