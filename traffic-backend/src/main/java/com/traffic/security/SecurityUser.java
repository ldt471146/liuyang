package com.traffic.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

public class SecurityUser implements UserDetails {

    private final Long userId;
    private final String username;
    private final String nickname;
    private final String password;
    private final Long roleId;
    private final String roleCode;
    private final Collection<? extends GrantedAuthority> authorities;

    public SecurityUser(Long userId, String username, String nickname, String password, Long roleId,
                        String roleCode, Collection<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.password = password;
        this.roleId = roleId;
        this.roleCode = roleCode;
        this.authorities = authorities;
    }

    public Long getUserId() {
        return userId;
    }

    public String getNickname() {
        return nickname;
    }

    public Long getRoleId() {
        return roleId;
    }

    public String getRoleCode() {
        return roleCode;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }
}
