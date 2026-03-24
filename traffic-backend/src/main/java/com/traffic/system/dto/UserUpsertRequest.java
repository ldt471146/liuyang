package com.traffic.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserUpsertRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    private String password;

    @NotBlank(message = "昵称不能为空")
    private String nickname;

    private Long roleId;

    @jakarta.validation.constraints.NotNull(message = "状态不能为空")
    private Integer status;
}
