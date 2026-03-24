package com.traffic.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserPageItem {

    private Long id;
    private String username;
    private String nickname;
    private Long roleId;
    private String roleName;
    private Integer status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
}
