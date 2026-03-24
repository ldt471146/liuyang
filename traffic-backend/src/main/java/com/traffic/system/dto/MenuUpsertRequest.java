package com.traffic.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MenuUpsertRequest {

    private Long parentId = 0L;

    @NotBlank(message = "菜单名称不能为空")
    private String name;

    @NotBlank(message = "路由路径不能为空")
    private String path;

    private String component;
    private String icon;

    @NotNull(message = "排序不能为空")
    private Integer sortOrder;

    private String permissionCode;

    @NotBlank(message = "菜单类型不能为空")
    private String menuType;

    @NotNull(message = "显示状态不能为空")
    private Integer visible;
}
