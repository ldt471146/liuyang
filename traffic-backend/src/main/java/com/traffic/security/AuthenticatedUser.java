package com.traffic.security;

import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

public final class AuthenticatedUser {

    private final Long userId;
    private final String username;
    private final String nickname;
    private final Long roleId;
    private final String roleCode;
    private final String tokenId;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(Long userId, String username, String nickname, Long roleId,
                             String roleCode, String tokenId,
                             Collection<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.roleId = roleId;
        this.roleCode = roleCode;
        this.tokenId = tokenId;
        this.authorities = authorities;
    }

    public Long userId() {
        return userId;
    }

    public String username() {
        return username;
    }

    public String nickname() {
        return nickname;
    }

    public Long roleId() {
        return roleId;
    }

    public String roleCode() {
        return roleCode;
    }

    public String tokenId() {
        return tokenId;
    }

    public Collection<? extends GrantedAuthority> authorities() {
        return authorities;
    }
}
