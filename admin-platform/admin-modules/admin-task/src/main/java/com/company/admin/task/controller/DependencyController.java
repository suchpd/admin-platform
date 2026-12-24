package com.company.admin.task.controller;

import com.company.admin.common.core.R;
import com.company.admin.task.domain.BizCrossTeamDependency;
import com.company.admin.task.domain.BizTaskDependency;
import com.company.admin.task.dto.WeightDto;
import com.company.admin.task.service.DependencyService;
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
 * 任务依赖 / 跨团队依赖接口。
 */
@Tag(name = "任务依赖")
@RestController
@RequestMapping("/pm/dependencies")
@RequiredArgsConstructor
@Validated
public class DependencyController {

    private final DependencyService dependencyService;

    @Operation(summary = "任务依赖列表（按任务或项目）")
    @PreAuthorize("@ss.hasPermi('pm:dependency:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping
    public R<List<BizTaskDependency>> list(@RequestParam(required = false) Long taskId,
                                           @RequestParam(required = false) Long projectId) {
        if (taskId != null) {
            return R.ok(dependencyService.listByTask(taskId));
        }
        return R.ok(dependencyService.listByProject(projectId));
    }

    @Operation(summary = "新增任务依赖")
    @PreAuthorize("@ss.hasPermi('pm:dependency:add')")
    @PostMapping
    public R<Long> add(@Valid @RequestBody WeightDto.DependencyReq req) {
        return R.ok(dependencyService.add(req));
    }

    @Operation(summary = "删除任务依赖")
    @PreAuthorize("@ss.hasPermi('pm:dependency:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        dependencyService.delete(id);
        return R.ok();
    }

    @Operation(summary = "跨团队依赖列表")
    @PreAuthorize("@ss.hasPermi('pm:dependency:cross:list') or @ss.hasPermi('pm:task:list')")
    @GetMapping("/cross")
    public R<List<BizCrossTeamDependency>> crossList(@RequestParam(required = false) Long projectId,
                                                     @RequestParam(required = false) String status,
                                                     @RequestParam(required = false) Long toTeamId) {
        return R.ok(dependencyService.crossList(projectId, status, toTeamId));
    }

    @Operation(summary = "发起跨团队依赖")
    @PreAuthorize("@ss.hasPermi('pm:dependency:cross:add')")
    @PostMapping("/cross")
    public R<Long> addCross(@Valid @RequestBody WeightDto.CrossDependencyReq req) {
        return R.ok(dependencyService.addCross(req));
    }

    @Operation(summary = "处理跨团队依赖（CONFIRMED / REJECTED）")
    @PreAuthorize("@ss.hasPermi('pm:dependency:cross:confirm')")
    @PutMapping("/cross/{id}/handle")
    public R<Void> handleCross(@PathVariable Long id, @RequestParam String status) {
        dependencyService.handleCross(id, status);
        return R.ok();
    }

    @Operation(summary = "删除跨团队依赖")
    @PreAuthorize("@ss.hasPermi('pm:dependency:cross:confirm')")
    @DeleteMapping("/cross/{id}")
    public R<Void> deleteCross(@PathVariable Long id) {
        dependencyService.deleteCross(id);
        return R.ok();
    }
}