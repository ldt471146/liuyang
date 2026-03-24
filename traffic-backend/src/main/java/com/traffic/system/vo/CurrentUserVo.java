package com.traffic.system.vo;

import lombok.Data;

import java.util.List;

@Data
public class CurrentUserVo {

    private Long id;
    private String username;
    private String nickname;
    private Long roleId;
    private String roleName;
    private String roleCode;
    private List<String> permissions;
    private List<MenuTreeNode> menus;
}
