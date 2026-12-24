package com.company.admin.project.controller;

import com.company.admin.common.core.R;
import com.company.admin.project.domain.BizMilestone;
import com.company.admin.project.dto.ProjectDto;
import com.company.admin.project.service.ProjectService;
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
 * 里程碑接口。
 */
@Tag(name = "里程碑")
@RestController
@RequestMapping("/pm/milestones")
@RequiredArgsConstructor
public class MilestoneController {

    private final ProjectService projectService;

    @Operation(summary = "项目里程碑列表")
    @PreAuthorize("@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list') or @ss.hasPermi('pm:iteration:list')")
    @GetMapping
    public R<List<BizMilestone>> list(@RequestParam Long projectId) {
        return R.ok(projectService.milestones(projectId));
    }

    @Operation(summary = "新增里程碑")
    @PreAuthorize("@ss.hasPermi('pm:project:milestone')")
    @PostMapping
    public R<Long> create(@RequestBody ProjectDto.MilestoneSaveReq req) {
        return R.ok(projectService.createMilestone(req));
    }

    @Operation(summary = "编辑里程碑")
    @PreAuthorize("@ss.hasPermi('pm:project:milestone')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody ProjectDto.MilestoneSaveReq req) {
        projectService.updateMilestone(id, req);
        return R.ok();
    }

    @Operation(summary = "删除里程碑")
    @PreAuthorize("@ss.hasPermi('pm:project:milestone')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        projectService.deleteMilestone(id);
        return R.ok();
    }
}