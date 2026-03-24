package com.traffic.transit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BusVehicleUpsertRequest {

    @NotBlank(message = "车牌号不能为空")
    private String plateNo;

    @NotNull(message = "所属线路不能为空")
    private Long lineId;

    @NotBlank(message = "车辆状态不能为空")
    private String status;

    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal speed;
}
