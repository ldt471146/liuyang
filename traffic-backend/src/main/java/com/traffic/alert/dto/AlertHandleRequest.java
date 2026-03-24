package com.traffic.alert.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlertHandleRequest {

    @NotBlank(message = "处理状态不能为空")
    private String status;
}
