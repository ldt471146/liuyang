package com.traffic.signal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SignalPlanUpsertRequest {

    @NotNull(message = "路口不能为空")
    private Long intersectionId;

    @NotBlank(message = "方案类型不能为空")
    private String planType;

    private String phaseConfig;
    private Integer cycleLength;
    private BigDecimal greenRatio;

    @NotNull(message = "启用状态不能为空")
    private Integer isActive;
}
