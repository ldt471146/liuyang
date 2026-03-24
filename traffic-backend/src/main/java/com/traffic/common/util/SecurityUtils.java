package com.traffic.common.util;

import com.traffic.common.exception.BusinessException;
import com.traffic.security.AuthenticatedUser;
import com.traffic.security.SecurityUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new BusinessException(401, "未登录");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedUser) {
            return ((AuthenticatedUser) principal).userId();
        }
        if (principal instanceof SecurityUser) {
            return ((SecurityUser) principal).getUserId();
        }
        throw new BusinessException(401, "未登录");
    }
}
