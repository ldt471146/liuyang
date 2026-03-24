package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.traffic.system.entity.SysConfig;
import com.traffic.system.entity.SysMenu;
import com.traffic.system.entity.SysRole;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysConfigMapper;
import com.traffic.system.mapper.SysMenuMapper;
import com.traffic.system.mapper.SysRoleMapper;
import com.traffic.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(10)
@RequiredArgsConstructor
public class StartupDataInitializer implements CommandLineRunner {

    private static final String ADMIN_PERMISSIONS = String.join(",",
            "dashboard:view",
            "system:user:manage",
            "system:role:manage",
            "system:menu:manage",
            "system:history:view",
            "system:config:manage",
            "signal:manage",
            "transit:manage",
            "alert:manage");

    private static final String OPERATOR_PERMISSIONS = "dashboard:view";

    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysConfigMapper sysConfigMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        SysRole adminRole = ensureRole("系统管理员", "ADMIN", ADMIN_PERMISSIONS, "拥有全部后台管理权限");
        ensureRole("调度员", "OPERATOR", OPERATOR_PERMISSIONS, "可查看系统总览");
        ensureMenus();
        ensureConfigs();
        ensureUser("admin", "系统管理员", adminRole.getId());
        upgradeExclusiveRoles();
    }

    private SysRole ensureRole(String name, String code, String permissions, String remark) {
        SysRole role = sysRoleMapper.findByCode(code);
        if (role != null) {
            role.setName(name);
            role.setPermissions(permissions);
            role.setRemark(remark);
            role.setStatus(1);
            sysRoleMapper.updateById(role);
            return role;
        }
        role = new SysRole();
        role.setName(name);
        role.setCode(code);
        role.setPermissions(permissions);
        role.setRemark(remark);
        role.setStatus(1);
        sysRoleMapper.insert(role);
        return role;
    }

    private void ensureUser(String username, String nickname, Long roleId) {
        if (sysUserMapper.findByUsername(username) != null) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setRoleId(roleId);
        user.setStatus(1);
        user.setPassword(passwordEncoder.encode("123456"));
        sysUserMapper.insert(user);
    }

    private void upgradeExclusiveRoles() {
        for (SysRole role : sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>())) {
            if (role.getCode() == null || !role.getCode().startsWith("USER_")) {
                continue;
            }
            String permissions = role.getPermissions();
            if (permissions != null
                    && !permissions.isBlank()
                    && !SysRoleService.LEGACY_EXCLUSIVE_PERMISSIONS.equals(permissions)) {
                continue;
            }
            role.setPermissions(SysRoleService.EXCLUSIVE_DEFAULT_PERMISSIONS);
            role.setRemark(SysRoleService.EXCLUSIVE_DEFAULT_REMARK);
            sysRoleMapper.updateById(role);
        }
    }

    private void ensureMenus() {
        SysMenu dashboard = ensureMenu(0L, "系统总览", "/dashboard", "dashboard/HomeView",
                "Monitor", 1, "dashboard:view", "MENU");

        SysMenu system = ensureMenu(0L, "系统管理", "/system", "",
                "Setting", 2, "", "DIRECTORY");

        ensureMenu(system.getId(), "用户管理", "/system/users", "system/UserView",
                "User", 1, "system:user:manage", "MENU");
        ensureMenu(system.getId(), "角色管理", "/system/roles", "system/RoleView",
                "CollectionTag", 2, "system:role:manage", "MENU");
        ensureMenu(system.getId(), "菜单管理", "/system/menus", "system/MenuView",
                "Menu", 3, "system:menu:manage", "MENU");
        ensureMenu(system.getId(), "运行记录", "/system/history", "system/HistoryView",
                "CollectionTag", 4, "system:history:view", "MENU");
        ensureMenu(system.getId(), "系统参数", "/system/configs", "system/ConfigView",
                "Setting", 5, "system:config:manage", "MENU");
        ensureMenu(system.getId(), "系统验证", "/system/diagnostics", "system/DiagnosticsView",
                "Monitor", 6, "system:history:view", "MENU");
        ensureMenu(0L, "信号调度", "/signal", "signal/SignalView",
                "Connection", 3, "signal:manage", "MENU");
        ensureMenu(0L, "公交调度", "/transit", "transit/TransitView",
                "Van", 4, "transit:manage", "MENU");
        ensureMenu(0L, "预警中心", "/alert", "alert/AlertView",
                "Bell", 5, "alert:manage", "MENU");
    }

    private void ensureConfigs() {
        ensureConfig("dashboard.refresh-seconds", "大屏刷新周期", "5", "dashboard", "前端大屏轮询刷新周期，单位秒");
        ensureConfig("alert.default-threshold", "默认预警阈值", "20", "alert", "新增预警规则时的默认阈值");
        ensureConfig("route.priority-speed", "优先车辆期望速度", "45", "transit", "应急优先路径估算速度，单位 km/h");
        ensureConfig("history.export-limit", "历史导出上限", "2000", "monitor", "单次历史导出最大记录数");
    }

    private void ensureConfig(String key, String name, String value, String category, String remark) {
        SysConfig config = sysConfigMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key)
                .last("limit 1"));
        if (config == null) {
            config = new SysConfig();
        }
        config.setConfigKey(key);
        config.setConfigName(name);
        config.setConfigValue(value);
        config.setCategory(category);
        config.setRemark(remark);
        if (config.getId() == null) {
            sysConfigMapper.insert(config);
        } else {
            sysConfigMapper.updateById(config);
        }
    }

    private SysMenu ensureMenu(Long parentId, String name, String path, String component, String icon,
                               int sortOrder, String permissionCode, String menuType) {
        SysMenu menu = sysMenuMapper.selectOne(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getPath, path)
                .last("limit 1"));
        if (menu == null) {
            menu = new SysMenu();
        }
        menu.setParentId(parentId);
        menu.setName(name);
        menu.setPath(path);
        menu.setComponent(component);
        menu.setIcon(icon);
        menu.setSortOrder(sortOrder);
        menu.setPermissionCode(permissionCode);
        menu.setMenuType(menuType);
        menu.setVisible(1);
        if (menu.getId() == null) {
            sysMenuMapper.insert(menu);
        } else {
            sysMenuMapper.updateById(menu);
        }
        return menu;
    }
}
