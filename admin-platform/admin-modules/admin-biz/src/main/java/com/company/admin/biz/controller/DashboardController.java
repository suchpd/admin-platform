package com.company.admin.biz.controller;

import com.company.admin.api.task.TaskStatsApi;
import com.company.admin.biz.service.DashboardService;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 工作台接口。
 */
@Tag(name = "工作台")
@RestController
@RequestMapping("/pm/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "工作台总览")
    @PreAuthorize("@ss.hasPermi('pm:dashboard:view')")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(dashboardService.overview());
    }

    @Operation(summary = "我的待办任务分页")
    @PreAuthorize("@ss.hasPermi('pm:dashboard:view')")
    @GetMapping("/my-tasks")
    public R<PageResult<TaskStatsApi.DashboardTaskVO>> myTasks(@RequestParam(defaultValue = "1") int pageNum,
                                                               @RequestParam(defaultValue = "8") int pageSize) {
        return R.ok(dashboardService.myTasks(pageNum, pageSize));
    }

    @Operation(summary = "范围内本周完成任务分页")
    @PreAuthorize("@ss.hasPermi('pm:dashboard:view')")
    @GetMapping("/completed-tasks")
    public R<PageResult<TaskStatsApi.DashboardTaskVO>> completedTasks(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "8") int pageSize) {
        return R.ok(dashboardService.completedTasks(start, end, pageNum, pageSize));
    }

    @Operation(summary = "范围内任务动态")
    @PreAuthorize("@ss.hasPermi('pm:dashboard:view')")
    @GetMapping("/activities")
    public R<List<TaskStatsApi.TaskActivityVO>> activities(@RequestParam(defaultValue = "12") int limit) {
        return R.ok(dashboardService.activities(limit));
    }

    @Operation(summary = "范围内成员任务负载")
    @PreAuthorize("@ss.hasPermi('pm:dashboard:view')")
    @GetMapping("/team-load")
    public R<List<TaskStatsApi.UserTaskLoad>> teamLoad() {
        return R.ok(dashboardService.teamLoad());
    }
}