package com.company.admin.system.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.system.dto.request.SysRoleQueryReq;
import com.company.admin.system.dto.request.SysRoleSaveReq;
import com.company.admin.system.dto.response.SysRoleResp;
import com.company.admin.system.service.SysRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

/**
 * 角色管理接口。
 * <p>角色的"功能权限"通过 menuIds 维护，"数据权限"通过 dataScope + deptIds 维护。</p>
 */
@Tag(name = "角色管理")
@RestController
@RequestMapping("/system/role")
@RequiredArgsConstructor
@Validated
public class SysRoleController {

    private final SysRoleService roleService;

    @Operation(summary = "分页查询角色")
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @GetMapping("/page")
    public R<PageResult<SysRoleResp>> page(@Valid SysRoleQueryReq req) {
        return R.ok(roleService.page(req));
    }

    @Operation(summary = "角色详情，含已分配菜单与部门")
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @GetMapping("/{roleId}")
    public R<SysRoleResp> detail(@PathVariable Long roleId) {
        return R.ok(roleService.detail(roleId));
    }

    @Operation(summary = "新增角色")
    @PreAuthorize("@ss.hasPermi('system:role:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysRoleSaveReq req) {
        return R.ok(roleService.create(req));
    }

    @Operation(summary = "修改角色")
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @PutMapping("/{roleId}")
    public R<Void> update(@PathVariable Long roleId, @Valid @RequestBody SysRoleSaveReq req) {
        roleService.update(roleId, req);
        return R.ok();
    }

    @Operation(summary = "删除角色，多个用逗号分隔")
    @PreAuthorize("@ss.hasPermi('system:role:remove')")
    @DeleteMapping("/{roleIds}")
    public R<Void> remove(@PathVariable List<Long> roleIds) {
        roleService.remove(roleIds);
        return R.ok();
    }

    @Operation(summary = "启用中的角色列表，供下拉选择")
    @PreAuthorize("@ss.hasPermi('system:role:list') or @ss.hasPermi('system:user:list')")
    @GetMapping("/option-list")
    public R<List<SysRoleResp>> optionList() {
        return R.ok(roleService.listEnabled());
    }
}
