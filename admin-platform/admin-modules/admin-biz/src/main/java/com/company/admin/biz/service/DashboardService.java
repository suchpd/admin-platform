package com.company.admin.biz.service;

import com.company.admin.api.collab.FeedbackStatsApi;
import com.company.admin.api.project.ProjectStatsApi;
import com.company.admin.api.task.TaskStatsApi;
import com.company.admin.api.team.TeamScopeApi;
import com.company.admin.common.core.PageResult;
import com.company.admin.framework.security.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工作台聚合服务：只依赖 admin-api 契约，跨模块数据通过契约获取。
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TeamScopeApi teamScopeApi;
    private final ProjectStatsApi projectStatsApi;
    private final TaskStatsApi taskStatsApi;
    private final FeedbackStatsApi feedbackStatsApi;

    public Map<String, Object> overview() {
        Long uid = LoginHelper.getUserId();
        List<Long> scope = teamScopeApi.resolveScopeUserIds(uid);
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime weekStart = monday.atStartOfDay();
        LocalDateTime weekEnd = monday.plusDays(7).atStartOfDay();

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("today", today);
        m.put("weekStart", monday);
        m.put("weekEnd", monday.plusDays(6));
        m.put("projectCount", projectStatsApi.countAllProjects());
        m.put("activeProjectCount", projectStatsApi.countActiveProjects());
        m.put("projectStatusCounts", projectStatsApi.countByStatus());
        m.put("isTeamLeader", teamScopeApi.isTeamLeader(uid));
        m.put("teamMemberCount", teamScopeApi.countTeamMembers(uid));
        m.put("scopeUserCount", scope.size());
        m.put("pendingFeedbackCount", feedbackStatsApi.countPending());
        m.put("myPendingTaskCount", taskStatsApi.countPendingByAssignee(uid));
        m.put("scopeCompletedThisWeek", taskStatsApi.countCompletedInRange(scope, weekStart, weekEnd));
        m.put("teamLoad", taskStatsApi.loadByUsers(scope));
        m.put("myTasks", taskStatsApi.pagePendingByAssignee(uid, 1, 8));
        m.put("recentActivities", taskStatsApi.recentActivities(scope, 12));
        return m;
    }

    public PageResult<TaskStatsApi.DashboardTaskVO> myTasks(int pageNum, int pageSize) {
        return taskStatsApi.pagePendingByAssignee(LoginHelper.getUserId(), pageNum, pageSize);
    }

    public PageResult<TaskStatsApi.DashboardTaskVO> completedTasks(LocalDateTime start, LocalDateTime end,
                                                                   int pageNum, int pageSize) {
        List<Long> scope = teamScopeApi.resolveScopeUserIds(LoginHelper.getUserId());
        if (start == null || end == null) {
            LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            start = monday.atStartOfDay();
            end = monday.plusDays(7).atStartOfDay();
        }
        return taskStatsApi.pageCompletedInRange(scope, start, end, pageNum, pageSize);
    }

    public List<TaskStatsApi.TaskActivityVO> activities(int limit) {
        List<Long> scope = teamScopeApi.resolveScopeUserIds(LoginHelper.getUserId());
        return taskStatsApi.recentActivities(scope, limit);
    }

    public List<TaskStatsApi.UserTaskLoad> teamLoad() {
        List<Long> scope = teamScopeApi.resolveScopeUserIds(LoginHelper.getUserId());
        return taskStatsApi.loadByUsers(scope);
    }
}