package com.traffic.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ConfigUpsertRequest {

    @NotBlank(message = "参数 Key 不能为空")
    private String configKey;

    @NotBlank(message = "参数名称不能为空")
    private String configName;

    private String configValue;
    private String category;
    private String remark;
}
