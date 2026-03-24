package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.common.util.SecurityUtils;
import com.traffic.system.dto.UserUpsertRequest;
import com.traffic.system.service.SysUserService;
import com.traffic.system.vo.UserPageItem;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/system/users")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('system:user:manage')")
public class SysUserController {

    private final SysUserService sysUserService;

    @GetMapping
    public ApiResponse<PageResponse<UserPageItem>> page(@Valid PageQuery query) {
        return ApiResponse.success(sysUserService.page(query));
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody UserUpsertRequest request) {
        sysUserService.create(request);
        return ApiResponse.success();
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody UserUpsertRequest request) {
        sysUserService.update(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sysUserService.delete(id, SecurityUtils.getCurrentUserId());
        return ApiResponse.success();
    }
}
