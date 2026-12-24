package com.company.admin.project.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.project.dto.ProjectDto;
import com.company.admin.project.service.ProjectService;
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
import java.util.Map;

/**
 * 项目管理接口。
 */
@Tag(name = "项目管理")
@RestController
@RequestMapping("/pm/projects")
@RequiredArgsConstructor
@Validated
public class ProjectController {

    private final ProjectService projectService;

    @Operation(summary = "项目分页")
    @PreAuthorize("@ss.hasPermi('pm:project:list')")
    @GetMapping("/page")
    public R<PageResult<ProjectDto.ProjectResp>> page(@Valid ProjectDto.ProjectQuery query) {
        return R.ok(projectService.page(query));
    }

    @Operation(summary = "项目下拉列表")
    @GetMapping("/all")
    public R<List<ProjectDto.ProjectResp>> all() {
        return R.ok(projectService.all());
    }

    @Operation(summary = "项目详情")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list') or @ss.hasPermi('pm:task:stats') or @ss.hasPermi('pm:iteration:list')")
    @GetMapping("/{id}")
    public R<ProjectDto.ProjectResp> detail(@PathVariable Long id) {
        return R.ok(projectService.detail(id));
    }

    @Operation(summary = "新建项目")
    @PreAuthorize("@ss.hasPermi('pm:project:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody ProjectDto.ProjectSaveReq req) {
        return R.ok(projectService.create(req));
    }

    @Operation(summary = "编辑项目")
    @PreAuthorize("@ss.hasPermi('pm:project:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody ProjectDto.ProjectSaveReq req) {
        projectService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除项目")
    @PreAuthorize("@ss.hasPermi('pm:project:remove')")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        projectService.remove(id);
        return R.ok();
    }

    @Operation(summary = "项目统计")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:stats')")
    @GetMapping("/{id}/stats")
    public R<Map<String, Object>> stats(@PathVariable Long id) {
        return R.ok(projectService.stats(id));
    }

    @Operation(summary = "项目成员列表")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}/members")
    public R<List<ProjectDto.MemberResp>> members(@PathVariable Long id) {
        return R.ok(projectService.members(id));
    }

    @Operation(summary = "添加项目成员")
    @PreAuthorize("@ss.hasPermi('pm:project:member')")
    @PostMapping("/{id}/members")
    public R<Void> addMembers(@PathVariable Long id, @RequestBody ProjectDto.MemberAddReq req) {
        projectService.addMembers(id, req);
        return R.ok();
    }

    @Operation(summary = "修改项目成员角色")
    @PreAuthorize("@ss.hasPermi('pm:project:member')")
    @PutMapping("/{id}/members/{userId}/role")
    public R<Void> changeMemberRole(@PathVariable Long id, @PathVariable Long userId,
                                    @RequestBody ProjectDto.MemberRoleReq req) {
        projectService.changeMemberRole(id, userId, req.getRole());
        return R.ok();
    }

    @Operation(summary = "移除项目成员")
    @PreAuthorize("@ss.hasPermi('pm:project:member')")
    @DeleteMapping("/{id}/members/{userId}")
    public R<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        projectService.removeMember(id, userId);
        return R.ok();
    }
}