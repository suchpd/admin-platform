package com.company.admin.system.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.system.dto.TeamDto;
import com.company.admin.system.service.TeamService;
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
 * 团队管理接口。
 */
@Tag(name = "团队管理")
@RestController
@RequestMapping("/system/team")
@RequiredArgsConstructor
@Validated
public class SysTeamController {

    private final TeamService teamService;

    @Operation(summary = "分页查询团队")
    @PreAuthorize("@ss.hasPermi('pm:team:list')")
    @GetMapping("/page")
    public R<PageResult<TeamDto.TeamResp>> page(@Valid TeamDto.TeamQuery query) {
        return R.ok(teamService.page(query));
    }

    @Operation(summary = "全部团队下拉")
    @PreAuthorize("@ss.hasPermi('pm:team:list') or @ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list') or @ss.hasPermi('pm:dashboard:view')")
    @GetMapping("/all")
    public R<List<TeamDto.TeamResp>> all() {
        return R.ok(teamService.all());
    }

    @Operation(summary = "新增团队")
    @PreAuthorize("@ss.hasPermi('pm:team:add')")
    @PostMapping
    public R<Long> create(@RequestBody TeamDto.TeamSaveReq req) {
        return R.ok(teamService.create(req));
    }

    @Operation(summary = "编辑团队")
    @PreAuthorize("@ss.hasPermi('pm:team:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody TeamDto.TeamSaveReq req) {
        teamService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除团队")
    @PreAuthorize("@ss.hasPermi('pm:team:remove')")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        teamService.remove(id);
        return R.ok();
    }

    @Operation(summary = "团队成员列表")
    @PreAuthorize("@ss.hasPermi('pm:team:list')")
    @GetMapping("/{id}/members")
    public R<List<TeamDto.TeamMemberResp>> members(@PathVariable Long id) {
        return R.ok(teamService.members(id));
    }

    @Operation(summary = "添加团队成员")
    @PreAuthorize("@ss.hasPermi('pm:team:member')")
    @PostMapping("/{id}/members")
    public R<Void> addMembers(@PathVariable Long id, @RequestBody TeamDto.TeamMemberSaveReq req) {
        teamService.addMembers(id, req);
        return R.ok();
    }

    @Operation(summary = "修改成员角色")
    @PreAuthorize("@ss.hasPermi('pm:team:member')")
    @PutMapping("/{teamId}/members/{userId}/role")
    public R<Void> changeMemberRole(@PathVariable Long teamId, @PathVariable Long userId,
                                    @RequestBody TeamDto.TeamMemberRoleReq req) {
        teamService.changeMemberRole(teamId, userId, req.getRole());
        return R.ok();
    }

    @Operation(summary = "移除团队成员")
    @PreAuthorize("@ss.hasPermi('pm:team:member')")
    @DeleteMapping("/{teamId}/members/{userId}")
    public R<Void> removeMember(@PathVariable Long teamId, @PathVariable Long userId) {
        teamService.removeMember(teamId, userId);
        return R.ok();
    }
}