package com.company.admin.project.controller;

import com.company.admin.common.core.R;
import com.company.admin.project.domain.BizModule;
import com.company.admin.project.dto.ProjectDto;
import com.company.admin.project.service.ModuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * 模块树接口。
 */
@Tag(name = "项目模块")
@RestController
@RequestMapping("/pm/modules")
@RequiredArgsConstructor
public class ModuleController {

    private final ModuleService moduleService;

    @Operation(summary = "模块树")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list') or @ss.hasPermi('pm:iteration:list')")
    @GetMapping("/tree")
    public R<List<BizModule>> tree(@RequestParam Long projectId) {
        return R.ok(moduleService.tree(projectId));
    }

    @Operation(summary = "末级模块下拉")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping("/leaves")
    public R<List<BizModule>> leaves(@RequestParam Long projectId) {
        return R.ok(moduleService.leaves(projectId));
    }

    @Operation(summary = "模块详情")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}")
    public R<BizModule> detail(@PathVariable Long id) {
        return R.ok(moduleService.detail(id));
    }

    @Operation(summary = "是否可添加子模块")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}/can-add-child")
    public R<Boolean> canAddChild(@PathVariable Long id) {
        return R.ok(moduleService.canAddChild(id));
    }

    @Operation(summary = "模块进度详情")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}/progress")
    public R<BizModule> progress(@PathVariable Long id) {
        return R.ok(moduleService.detail(id));
    }

    @Operation(summary = "新增模块")
    @PreAuthorize("@ss.hasPermi('pm:project:module')")
    @PostMapping
    public R<Long> create(@RequestBody ProjectDto.ModuleSaveReq req) {
        return R.ok(moduleService.create(req));
    }

    @Operation(summary = "编辑模块")
    @PreAuthorize("@ss.hasPermi('pm:project:module')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody ProjectDto.ModuleSaveReq req) {
        moduleService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "移动模块")
    @PreAuthorize("@ss.hasPermi('pm:project:module')")
    @PostMapping("/{id}/move")
    public R<Void> move(@PathVariable Long id, @RequestBody ProjectDto.ModuleMoveReq req) {
        moduleService.move(id, req);
        return R.ok();
    }

    @Operation(summary = "删除模块")
    @PreAuthorize("@ss.hasPermi('pm:project:module')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        moduleService.delete(id);
        return R.ok();
    }

    @Operation(summary = "刷新项目统计（模块/里程碑/项目进度）")
    @PreAuthorize("@ss.hasPermi('pm:project:module')")
    @PostMapping("/projects/{projectId}/refresh-stats")
    public R<Void> refreshStats(@PathVariable Long projectId) {
        moduleService.refreshStats(projectId);
        return R.ok();
    }
}