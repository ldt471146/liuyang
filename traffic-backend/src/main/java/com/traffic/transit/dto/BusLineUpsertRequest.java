package com.traffic.transit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BusLineUpsertRequest {

    @NotBlank(message = "线路编号不能为空")
    private String lineNo;

    @NotBlank(message = "线路名称不能为空")
    private String name;

    private String stations;
    private BigDecimal totalLength;

    @NotNull(message = "状态不能为空")
    private Integer status;
}
