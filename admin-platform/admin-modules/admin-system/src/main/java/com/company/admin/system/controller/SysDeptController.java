package com.company.admin.system.controller;

import com.company.admin.common.core.R;
import com.company.admin.system.domain.SysDept;
import com.company.admin.system.dto.request.SysDeptSaveReq;
import com.company.admin.system.service.SysDeptService;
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
 * 部门管理接口。
 * <p>用户归属、角色数据范围都依赖部门树，所以查询接口对多个权限位开放。</p>
 */
@Tag(name = "部门管理")
@RestController
@RequestMapping("/system/dept")
@RequiredArgsConstructor
@Validated
public class SysDeptController {

    private final SysDeptService deptService;

    @Operation(summary = "部门树（仅启用）")
    @PreAuthorize("@ss.hasPermi('system:dept:list') or @ss.hasPermi('system:user:list') or @ss.hasPermi('system:role:list')")
    @GetMapping("/tree")
    public R<List<SysDept>> tree() {
        return R.ok(deptService.tree());
    }

    @Operation(summary = "部门树（含停用，组织架构管理使用）")
    @PreAuthorize("@ss.hasPermi('system:dept:list') or @ss.hasPermi('system:user:list')")
    @GetMapping("/tree-all")
    public R<List<SysDept>> treeAll() {
        return R.ok(deptService.treeAll());
    }

    @Operation(summary = "部门扁平列表")
    @PreAuthorize("@ss.hasPermi('system:dept:list') or @ss.hasPermi('system:user:list')")
    @GetMapping("/list")
    public R<List<SysDept>> list() {
        return R.ok(deptService.list());
    }

    @Operation(summary = "新增部门")
    @PreAuthorize("@ss.hasPermi('system:dept:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysDeptSaveReq req) {
        return R.ok(deptService.create(req));
    }

    @Operation(summary = "修改部门")
    @PreAuthorize("@ss.hasPermi('system:dept:edit')")
    @PutMapping("/{deptId}")
    public R<Void> update(@PathVariable Long deptId, @Valid @RequestBody SysDeptSaveReq req) {
        deptService.update(deptId, req);
        return R.ok();
    }

    @Operation(summary = "删除部门")
    @PreAuthorize("@ss.hasPermi('system:dept:remove')")
    @DeleteMapping("/{deptId}")
    public R<Void> remove(@PathVariable Long deptId) {
        deptService.remove(deptId);
        return R.ok();
    }
}
