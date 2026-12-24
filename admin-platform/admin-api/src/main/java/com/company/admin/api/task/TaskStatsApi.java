package com.company.admin.api.task;

import com.company.admin.common.core.PageResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务统计契约。由 admin-task 实现，供工作台聚合使用。
 */
public interface TaskStatsApi {

    /** 指定负责人未完成任务数 */
    long countPendingByAssignee(Long userId);

    /** 指定用户集合在时间范围内完成的任务数 */
    long countCompletedInRange(List<Long> userIds, LocalDateTime start, LocalDateTime end);

    /** 指定用户集合的任务负载（待办/进行中/已完成） */
    List<UserTaskLoad> loadByUsers(List<Long> userIds);

    /** 本人的待办任务分页 */
    PageResult<DashboardTaskVO> pagePendingByAssignee(Long userId, int pageNum, int pageSize);

    /** 指定用户集合在时间范围内完成的任务分页 */
    PageResult<DashboardTaskVO> pageCompletedInRange(List<Long> userIds, LocalDateTime start, LocalDateTime end,
                                                     int pageNum, int pageSize);

    /** 指定用户集合的任务动态 */
    List<TaskActivityVO> recentActivities(List<Long> userIds, int limit);

    record UserTaskLoad(Long userId, String nickname, long todo, long inProgress, long done) {
    }

    record DashboardTaskVO(Long taskId, Long projectId, String title, String priority, String status,
                           LocalDate dueDate, Long assigneeId, String assigneeName,
                           LocalDateTime completedAt, LocalDateTime progressUpdatedAt) {
    }

    record TaskActivityVO(Long id, String userName, String action, String detail, Long taskId, String taskTitle,
                          LocalDateTime createdAt) {
    }
}