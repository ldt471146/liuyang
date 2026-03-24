package com.traffic.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AlertRuleUpsertRequest {

    @NotBlank(message = "规则名称不能为空")
    private String name;

    @NotBlank(message = "规则类型不能为空")
    private String type;

    private String conditionJson;

    @NotBlank(message = "预警等级不能为空")
    private String level;

    @NotNull(message = "启用状态不能为空")
    private Integer enabled;
}
