package com.traffic.security;

import com.traffic.system.entity.SysRole;
import com.traffic.system.entity.SysUser;
import com.traffic.system.mapper.SysRoleMapper;
import com.traffic.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SecurityUserDetailsService implements UserDetailsService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new UsernameNotFoundException("用户已停用");
        }
        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        if (role == null) {
            throw new UsernameNotFoundException("用户角色不存在");
        }
        Set<SimpleGrantedAuthority> authorities = new LinkedHashSet<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode()));
        if (StringUtils.hasText(role.getPermissions())) {
            for (String permission : role.getPermissions().split(",")) {
                authorities.add(new SimpleGrantedAuthority(permission.trim()));
            }
        }
        return new SecurityUser(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getPassword(),
                role.getId(),
                role.getCode(),
                authorities
        );
    }
}
