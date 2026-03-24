package com.traffic.system.controller;

import com.traffic.common.api.ApiResponse;
import com.traffic.system.dto.MenuUpsertRequest;
import com.traffic.system.service.SysMenuService;
import com.traffic.system.vo.MenuTreeNode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/system/menus")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('system:menu:manage')")
public class SysMenuController {

    private final SysMenuService sysMenuService;

    @GetMapping("/tree")
    public ApiResponse<List<MenuTreeNode>> tree() {
        return ApiResponse.success(sysMenuService.tree());
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody MenuUpsertRequest request) {
        sysMenuService.create(request);
        return ApiResponse.success();
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody MenuUpsertRequest request) {
        sysMenuService.update(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sysMenuService.delete(id);
        return ApiResponse.success();
    }
}
