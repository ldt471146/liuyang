package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.util.IpUtils;
import com.traffic.common.util.SecurityUtils;
import com.traffic.system.dto.LoginRequest;
import com.traffic.system.service.AuthService;
import com.traffic.system.vo.CurrentUserVo;
import com.traffic.system.vo.LoginResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.success(authService.login(request, IpUtils.resolveIp(httpRequest)));
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserVo> me() {
        return ApiResponse.success(authService.profile(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            HttpServletRequest httpRequest) {
        authService.logout(authorization, SecurityUtils.getCurrentUserId(), IpUtils.resolveIp(httpRequest));
        return ApiResponse.success();
    }
}
