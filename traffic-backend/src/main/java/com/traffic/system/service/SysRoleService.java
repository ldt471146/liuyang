package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.exception.BusinessException;
import com.traffic.system.dto.RoleUpsertRequest;
import com.traffic.system.entity.SysRole;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysRoleMapper;
import com.traffic.system.mapper.SysUserMapper;
import com.traffic.system.vo.RolePageItem;
import com.traffic.system.vo.RoleOption;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRoleService {

    public static final String LEGACY_EXCLUSIVE_PERMISSIONS = "dashboard:view";
    public static final String EXCLUSIVE_DEFAULT_PERMISSIONS = String.join(",",
            "dashboard:view",
            "system:user:manage",
            "system:role:manage",
            "system:menu:manage",
            "system:history:view",
            "system:config:manage");
    public static final String EXCLUSIVE_DEFAULT_REMARK = "系统根据用户自动创建的专属角色，默认开通系统管理权限";

    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;
    private final SysLogService sysLogService;

    public PageResponse<RolePageItem> page(PageQuery query) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(SysRole::getName, query.getKeyword())
                    .or()
                    .like(SysRole::getCode, query.getKeyword()));
        }
        wrapper.orderByDesc(SysRole::getCreatedAt);
        Page<SysRole> page = sysRoleMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<Long> roleIds = page.getRecords().stream().map(SysRole::getId).toList();
        Map<Long, List<SysUser>> userMap = roleIds.isEmpty()
                ? Map.of()
                : sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getRoleId, roleIds)).stream()
                .collect(Collectors.groupingBy(SysUser::getRoleId));
        List<RolePageItem> records = page.getRecords().stream().map(role -> {
            RolePageItem item = new RolePageItem();
            BeanUtils.copyProperties(role, item);
            List<SysUser> users = userMap.getOrDefault(role.getId(), List.of());
            item.setUserCount((long) users.size());
            item.setPermissionCount(countPermissions(role.getPermissions()));
            item.setBoundUsers(formatBoundUsers(users));
            return item;
        }).toList();
        return PageResponse.of(page, records);
    }

    public List<RoleOption> options() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getStatus, 1)
                        .orderByAsc(SysRole::getId))
                .stream()
                .map(role -> new RoleOption(role.getId(), role.getName(), role.getCode()))
                .toList();
    }

    public Map<Long, SysRole> roleMap() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId)).stream()
                .collect(Collectors.toMap(SysRole::getId, Function.identity()));
    }

    public SysRole requireById(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        return role;
    }

    @Transactional
    public SysRole createExclusiveRole(String username, String nickname, Integer status) {
        SysRole role = new SysRole();
        role.setName(buildExclusiveRoleName(nickname, username));
        role.setCode(nextExclusiveRoleCode(username));
        role.setPermissions(EXCLUSIVE_DEFAULT_PERMISSIONS);
        role.setRemark(EXCLUSIVE_DEFAULT_REMARK);
        role.setStatus(status == null ? 1 : status);
        sysRoleMapper.insert(role);
        return role;
    }

    @Transactional
    public void create(RoleUpsertRequest request) {
        ensureCodeUnique(request.getCode(), null);
        SysRole role = new SysRole();
        BeanUtils.copyProperties(request, role);
        sysRoleMapper.insert(role);
        sysLogService.recordCurrent("新增角色：" + request.getName());
    }

    @Transactional
    public void update(Long id, RoleUpsertRequest request) {
        SysRole role = requireById(id);
        ensureCodeUnique(request.getCode(), id);
        BeanUtils.copyProperties(request, role);
        role.setId(id);
        sysRoleMapper.updateById(role);
        sysLogService.recordCurrent("更新角色：" + request.getName());
    }

    @Transactional
    public void delete(Long id) {
        SysRole role = requireById(id);
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRoleId, id));
        if (count != null && count > 0) {
            throw new BusinessException("当前角色下仍存在用户，不能删除");
        }
        sysRoleMapper.deleteById(role.getId());
        sysLogService.recordCurrent("删除角色：" + role.getName());
    }

    private void ensureCodeUnique(String code, Long excludeId) {
        SysRole existing = sysRoleMapper.findByCode(code);
        if (existing != null && !existing.getId().equals(excludeId)) {
            throw new BusinessException("角色编码已存在");
        }
    }

    private int countPermissions(String permissions) {
        if (!StringUtils.hasText(permissions)) {
            return 0;
        }
        return (int) Arrays.stream(permissions.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .count();
    }

    private String formatBoundUsers(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return "-";
        }
        List<String> labels = new ArrayList<>();
        for (SysUser user : users) {
            String nickname = StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
            labels.add(nickname + " / " + user.getUsername());
        }
        if (labels.size() <= 2) {
            return String.join("、", labels);
        }
        return String.join("、", labels.subList(0, 2)) + " 等 " + labels.size() + " 人";
    }

    private String buildExclusiveRoleName(String nickname, String username) {
        String baseName = StringUtils.hasText(nickname) ? nickname : username;
        return baseName + "专属角色";
    }

    private String nextExclusiveRoleCode(String username) {
        String normalized = username == null ? "" : username.trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_");
        normalized = normalized.replaceAll("^_+|_+$", "");
        if (!StringUtils.hasText(normalized)) {
            normalized = "USER";
        }
        String candidate = "USER_" + normalized;
        if (sysRoleMapper.findByCode(candidate) == null) {
            return candidate;
        }
        int index = 2;
        while (sysRoleMapper.findByCode(candidate + "_" + index) != null) {
            index++;
        }
        return candidate + "_" + index;
    }
}
