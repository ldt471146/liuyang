package com.traffic.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RolePageItem {

    private Long id;
    private String name;
    private String code;
    private String permissions;
    private String remark;
    private Integer status;
    private LocalDateTime createdAt;
    private Long userCount;
    private Integer permissionCount;
    private String boundUsers;
}
