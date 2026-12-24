package com.company.admin.system.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.system.dto.request.SysUserChangePasswordReq;
import com.company.admin.system.dto.request.SysUserCreateReq;
import com.company.admin.system.dto.request.SysUserQueryReq;
import com.company.admin.system.dto.request.SysUserResetPasswordReq;
import com.company.admin.system.dto.request.SysUserStatusReq;
import com.company.admin.system.dto.request.SysUserUpdateReq;
import com.company.admin.system.dto.response.SysUserOptionResp;
import com.company.admin.system.dto.response.SysUserResp;
import com.company.admin.system.service.SysUserService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理接口。功能权限通过 @PreAuthorize 校验，数据权限由 Mapper 上的 @DataScope 控制。
 */
@Tag(name = "用户管理")
@RestController
@RequestMapping("/system/user")
@RequiredArgsConstructor
@Validated
public class SysUserController {

    private final SysUserService userService;

    @Operation(summary = "分页查询用户")
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @GetMapping("/page")
    public R<PageResult<SysUserResp>> page(@Valid SysUserQueryReq req) {
        return R.ok(userService.page(req));
    }

    @Operation(summary = "人员下拉选项")
    @GetMapping("/options")
    public R<List<SysUserOptionResp>> options(@RequestParam(required = false) String keyword) {
        return R.ok(userService.options(keyword));
    }

    @Operation(summary = "新增用户")
    @PreAuthorize("@ss.hasPermi('system:user:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysUserCreateReq req) {
        return R.ok(userService.create(req));
    }

    @Operation(summary = "编辑用户")
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @PutMapping("/{userId}")
    public R<Void> update(@PathVariable Long userId, @Valid @RequestBody SysUserUpdateReq req) {
        userService.update(userId, req);
        return R.ok();
    }

    @Operation(summary = "删除用户，支持逗号分隔批量")
    @PreAuthorize("@ss.hasPermi('system:user:remove')")
    @DeleteMapping("/{userIds}")
    public R<Void> remove(@PathVariable List<Long> userIds) {
        userService.remove(userIds);
        return R.ok();
    }

    @Operation(summary = "启停用用户")
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @PutMapping("/{userId}/status")
    public R<Void> changeStatus(@PathVariable Long userId, @Valid @RequestBody SysUserStatusReq req) {
        userService.changeStatus(userId, req);
        return R.ok();
    }

    @Operation(summary = "重置用户密码")
    @PreAuthorize("@ss.hasPermi('system:user:resetPwd')")
    @PostMapping("/{userId}/reset-password")
    public R<Void> resetPassword(@PathVariable Long userId, @Valid @RequestBody SysUserResetPasswordReq req) {
        userService.resetPassword(userId, req);
        return R.ok();
    }

    @Operation(summary = "当前登录用户修改密码")
    @PutMapping("/password")
    public R<Void> changePassword(@Valid @RequestBody SysUserChangePasswordReq req) {
        userService.changePassword(req);
        return R.ok();
    }

    @Operation(summary = "查询用户已分配的角色")
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @GetMapping("/{userId}/role-ids")
    public R<List<Long>> roleIds(@PathVariable Long userId) {
        return R.ok(userService.roleIds(userId));
    }

    @Operation(summary = "分配用户角色，全量覆盖")
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @PutMapping("/{userId}/roles")
    public R<Void> assignRoles(@PathVariable Long userId, @RequestBody List<Long> roleIds) {
        userService.assignRoles(userId, roleIds);
        return R.ok();
    }
}