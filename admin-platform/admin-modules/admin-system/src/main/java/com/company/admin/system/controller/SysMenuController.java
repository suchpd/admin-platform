package com.company.admin.system.controller;

import com.company.admin.common.core.R;
import com.company.admin.system.domain.SysMenu;
import com.company.admin.system.dto.request.SysMenuSaveReq;
import com.company.admin.system.service.SysMenuService;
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
 * 菜单管理接口。
 */
@Tag(name = "菜单管理")
@RestController
@RequestMapping("/system/menu")
@RequiredArgsConstructor
@Validated
public class SysMenuController {

    private final SysMenuService menuService;

    @Operation(summary = "菜单树，含按钮节点")
    @PreAuthorize("@ss.hasPermi('system:menu:list') or @ss.hasPermi('system:role:list')")
    @GetMapping("/tree")
    public R<List<SysMenu>> tree() {
        return R.ok(menuService.tree());
    }

    @Operation(summary = "菜单扁平列表")
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @GetMapping("/list")
    public R<List<SysMenu>> list() {
        return R.ok(menuService.list());
    }

    @Operation(summary = "新增菜单")
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysMenuSaveReq req) {
        return R.ok(menuService.create(req));
    }

    @Operation(summary = "修改菜单")
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PutMapping("/{menuId}")
    public R<Void> update(@PathVariable Long menuId, @Valid @RequestBody SysMenuSaveReq req) {
        menuService.update(menuId, req);
        return R.ok();
    }

    @Operation(summary = "删除菜单")
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @DeleteMapping("/{menuId}")
    public R<Void> remove(@PathVariable Long menuId) {
        menuService.remove(menuId);
        return R.ok();
    }
}
