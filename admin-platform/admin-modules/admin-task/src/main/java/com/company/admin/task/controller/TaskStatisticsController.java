package com.company.admin.task.controller;

import com.company.admin.common.core.R;
import com.company.admin.task.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 任务统计接口。
 */
@Tag(name = "任务统计")
@RestController
@RequestMapping("/pm/task-statistics")
@RequiredArgsConstructor
public class TaskStatisticsController {

    private final TaskService taskService;

    @Operation(summary = "按维度统计任务（status/priority/assignee/module/team/iteration）")
    @PreAuthorize("@ss.hasPermi('pm:task:stats') or @ss.hasPermi('pm:task:list')")
    @GetMapping
    public R<Map<String, Object>> stats(@RequestParam(defaultValue = "status") String dimension,
                                        @RequestParam(required = false) Long projectId,
                                        @RequestParam(required = false) Long iterationId,
                                        @RequestParam(required = false) Long teamId) {
        return R.ok(taskService.stats(dimension, projectId, iterationId, teamId));
    }
}