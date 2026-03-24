package com.traffic.signal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class IntersectionUpsertRequest {

    @NotBlank(message = "路口名称不能为空")
    private String name;

    @NotNull(message = "经度不能为空")
    private BigDecimal lng;

    @NotNull(message = "纬度不能为空")
    private BigDecimal lat;

    @NotNull(message = "相位数不能为空")
    private Integer phaseCount;

    @NotNull(message = "状态不能为空")
    private Integer status;
}
