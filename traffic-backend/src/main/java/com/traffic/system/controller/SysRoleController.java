package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.common.api.PageQuery;
import com.traffic.common.api.PageResponse;
import com.traffic.system.dto.RoleUpsertRequest;
import com.traffic.system.entity.SysRole;
import com.traffic.system.service.SysRoleService;
import com.traffic.system.vo.RolePageItem;
import com.traffic.system.vo.RoleOption;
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

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/system/roles")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('system:role:manage')")
public class SysRoleController {

    private final SysRoleService sysRoleService;

    @GetMapping
    public ApiResponse<PageResponse<RolePageItem>> page(@Valid PageQuery query) {
        return ApiResponse.success(sysRoleService.page(query));
    }

    @GetMapping("/options")
    public ApiResponse<List<RoleOption>> options() {
        return ApiResponse.success(sysRoleService.options());
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody RoleUpsertRequest request) {
        sysRoleService.create(request);
        return ApiResponse.success();
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody RoleUpsertRequest request) {
        sysRoleService.update(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sysRoleService.delete(id);
        return ApiResponse.success();
    }
}
