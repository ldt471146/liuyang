package com.traffic.system.service;

import com.traffic.common.exception.BusinessException;
import com.traffic.security.JwtTokenProvider;
import com.traffic.security.SecurityUser;
import com.traffic.security.TokenBlacklistService;
import com.traffic.system.dto.LoginRequest;
import com.traffic.system.entity.SysRole;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysUserMapper;
import com.traffic.system.vo.CurrentUserVo;
import com.traffic.system.vo.LoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final SysUserMapper sysUserMapper;
    private final SysRoleService sysRoleService;
    private final SysMenuService sysMenuService;
    private final SysLogService sysLogService;

    @Transactional
    public LoginResponse login(LoginRequest request, String ip) {
        SecurityUser securityUser = (SecurityUser) authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())).getPrincipal();
        SysUser user = sysUserMapper.selectById(securityUser.getUserId());
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setLastLoginAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
        sysLogService.record(user.getId(), "用户登录", ip);
        String token = jwtTokenProvider.createToken(securityUser);
        return new LoginResponse(token, profile(user));
    }

    public CurrentUserVo profile(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return profile(user);
    }

    public void logout(String authorization, Long userId, String ip) {
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            try {
                var authUser = jwtTokenProvider.parseToken(token);
                tokenBlacklistService.blacklist(authUser.tokenId(), jwtTokenProvider.getRemainingMillis(token));
            } catch (Exception ignored) {
            }
        }
        if (userId != null) {
            sysLogService.record(userId, "用户退出", ip);
        }
    }

    private CurrentUserVo profile(SysUser user) {
        SysRole role = sysRoleService.requireById(user.getRoleId());
        Set<String> permissions = new LinkedHashSet<>();
        if (StringUtils.hasText(role.getPermissions())) {
            for (String permission : role.getPermissions().split(",")) {
                permissions.add(permission.trim());
            }
        }
        CurrentUserVo vo = new CurrentUserVo();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRoleId(role.getId());
        vo.setRoleName(role.getName());
        vo.setRoleCode(role.getCode());
        vo.setPermissions(List.copyOf(permissions));
        vo.setMenus(sysMenuService.menuTreeForPermissions(permissions));
        return vo;
    }
}
