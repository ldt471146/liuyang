package com.traffic.data.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TrafficFlowIngestRequest {

    @NotNull(message = "路口不能为空")
    private Long intersectionId;

    @NotBlank(message = "方向不能为空")
    private String direction;

    @Min(value = 0, message = "流量不能小于 0")
    private Integer volume;

    @NotNull(message = "速度不能为空")
    private BigDecimal speed;

    @NotNull(message = "占有率不能为空")
    private BigDecimal occupancy;

    private LocalDateTime timestamp;
}
