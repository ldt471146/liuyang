package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.exception.BusinessException;
import com.traffic.system.dto.UserUpsertRequest;
import com.traffic.system.entity.SysRole;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysRoleMapper;
import com.traffic.system.mapper.SysUserMapper;
import com.traffic.system.vo.UserPageItem;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SysUserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleService sysRoleService;
    private final PasswordEncoder passwordEncoder;
    private final SysLogService sysLogService;

    public PageResponse<UserPageItem> page(PageQuery query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(SysUser::getUsername, query.getKeyword())
                    .or()
                    .like(SysUser::getNickname, query.getKeyword()));
        }
        wrapper.orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> page = sysUserMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        Map<Long, SysRole> roleMap = sysRoleService.roleMap();
        List<UserPageItem> records = page.getRecords().stream().map(user -> {
            UserPageItem item = new UserPageItem();
            BeanUtils.copyProperties(user, item);
            SysRole role = roleMap.get(user.getRoleId());
            item.setRoleName(role == null ? "-" : role.getName());
            return item;
        }).toList();
        return PageResponse.of(page, records);
    }

    public SysUser requireById(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    @Transactional
    public void create(UserUpsertRequest request) {
        ensureUsernameUnique(request.getUsername(), null);
        Long roleId = request.getRoleId();
        if (roleId == null || roleId <= 0) {
            roleId = sysRoleService.createExclusiveRole(request.getUsername(), request.getNickname(), request.getStatus()).getId();
        } else {
            sysRoleService.requireById(roleId);
        }
        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        user.setRoleId(roleId);
        user.setPassword(passwordEncoder.encode(StringUtils.hasText(request.getPassword()) ? request.getPassword() : "123456"));
        sysUserMapper.insert(user);
        sysLogService.recordCurrent("新增用户：" + request.getUsername());
    }

    @Transactional
    public void update(Long id, UserUpsertRequest request) {
        SysUser existing = requireById(id);
        ensureUsernameUnique(request.getUsername(), id);
        Long roleId = request.getRoleId();
        if (roleId != null && roleId > 0) {
            sysRoleService.requireById(roleId);
            existing.setRoleId(roleId);
        }
        existing.setUsername(request.getUsername());
        existing.setNickname(request.getNickname());
        existing.setStatus(request.getStatus());
        if (StringUtils.hasText(request.getPassword())) {
            existing.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        sysUserMapper.updateById(existing);
        sysLogService.recordCurrent("更新用户：" + request.getUsername());
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new BusinessException("不能删除当前登录用户");
        }
        SysUser user = requireById(id);
        sysUserMapper.deleteById(id);
        cleanupExclusiveRole(user.getRoleId());
        sysLogService.recordCurrent("删除用户 ID：" + id);
    }

    private void ensureUsernameUnique(String username, Long excludeId) {
        SysUser existing = sysUserMapper.findByUsername(username);
        if (existing != null && !existing.getId().equals(excludeId)) {
            throw new BusinessException("用户名已存在");
        }
    }

    private void cleanupExclusiveRole(Long roleId) {
        if (roleId == null) {
            return;
        }
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRoleId, roleId));
        if (count != null && count > 0) {
            return;
        }
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role != null && StringUtils.hasText(role.getCode()) && role.getCode().startsWith("USER_")) {
            sysRoleMapper.deleteById(roleId);
        }
    }
}
