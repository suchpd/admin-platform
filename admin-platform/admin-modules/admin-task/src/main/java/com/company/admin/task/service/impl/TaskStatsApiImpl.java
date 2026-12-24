package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.api.common.UserBasic;
import com.company.admin.api.task.TaskStatsApi;
import com.company.admin.common.core.PageResult;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskLog;
import com.company.admin.task.mapper.BizTaskLogMapper;
import com.company.admin.task.mapper.BizTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 任务统计契约实现（供工作台聚合）。
 */
@Service
@RequiredArgsConstructor
public class TaskStatsApiImpl implements TaskStatsApi {

    private final BizTaskMapper taskMapper;
    private final BizTaskLogMapper taskLogMapper;

    @Override
    public long countPendingByAssignee(Long userId) {
        if (userId == null) {
            return 0;
        }
        return taskMapper.selectCount(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getAssigneeId, userId)
                .ne(BizTask::getStatus, "DONE"));
    }

    @Override
    public long countCompletedInRange(List<Long> userIds, LocalDateTime start, LocalDateTime end) {
        List<Long> ids = clean(userIds);
        if (ids.isEmpty()) {
            return 0;
        }
        return taskMapper.selectCount(new LambdaQueryWrapper<BizTask>()
                .in(BizTask::getAssigneeId, ids)
                .eq(BizTask::getStatus, "DONE")
                .ge(start != null, BizTask::getCompletedAt, start)
                .le(end != null, BizTask::getCompletedAt, end));
    }

    @Override
    public List<UserTaskLoad> loadByUsers(List<Long> userIds) {
        List<Long> ids = clean(userIds);
        List<UserTaskLoad> list = new ArrayList<>();
        if (ids.isEmpty()) {
            return list;
        }
        Map<Long, String> names = userNames(ids);
        for (Long uid : ids) {
            long todo = countByStatus(uid, List.of("TODO"));
            long doing = countByStatus(uid, List.of("IN_PROGRESS", "TESTING"));
            long done = countByStatus(uid, List.of("DONE"));
            list.add(new UserTaskLoad(uid, names.getOrDefault(uid, "用户" + uid), todo, doing, done));
        }
        return list;
    }

    private long countByStatus(Long uid, List<String> statuses) {
        return taskMapper.selectCount(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getAssigneeId, uid)
                .in(BizTask::getStatus, statuses));
    }

    @Override
    public PageResult<DashboardTaskVO> pagePendingByAssignee(Long userId, int pageNum, int pageSize) {
        if (userId == null) {
            return PageResult.of(List.of(), 0L);
        }
        Page<BizTask> page = new Page<>(Math.max(1, pageNum), Math.max(1, Math.min(pageSize, 100)));
        IPage<BizTask> result = taskMapper.selectPage(page, new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getAssigneeId, userId)
                .ne(BizTask::getStatus, "DONE")
                .orderByAsc(BizTask::getDueDate)
                .orderByDesc(BizTask::getId));
        List<DashboardTaskVO> rows = toVOs(result.getRecords());
        return PageResult.of(rows, result.getTotal());
    }

    @Override
    public PageResult<DashboardTaskVO> pageCompletedInRange(List<Long> userIds, LocalDateTime start, LocalDateTime end,
                                                            int pageNum, int pageSize) {
        List<Long> ids = clean(userIds);
        if (ids.isEmpty()) {
            return PageResult.of(List.of(), 0L);
        }
        Page<BizTask> page = new Page<>(Math.max(1, pageNum), Math.max(1, Math.min(pageSize, 100)));
        IPage<BizTask> result = taskMapper.selectPage(page, new LambdaQueryWrapper<BizTask>()
                .in(BizTask::getAssigneeId, ids)
                .eq(BizTask::getStatus, "DONE")
                .ge(start != null, BizTask::getCompletedAt, start)
                .le(end != null, BizTask::getCompletedAt, end)
                .orderByDesc(BizTask::getCompletedAt)
                .orderByDesc(BizTask::getId));
        List<DashboardTaskVO> rows = toVOs(result.getRecords());
        return PageResult.of(rows, result.getTotal());
    }

    @Override
    public List<TaskActivityVO> recentActivities(List<Long> userIds, int limit) {
        List<Long> ids = clean(userIds);
        if (ids.isEmpty()) {
            return List.of();
        }
        int max = Math.max(1, Math.min(limit, 50));
        List<BizTaskLog> logs = taskLogMapper.selectList(new LambdaQueryWrapper<BizTaskLog>()
                .in(BizTaskLog::getUserId, ids)
                .orderByDesc(BizTaskLog::getId)
                .last("LIMIT " + max));
        if (logs.isEmpty()) {
            return List.of();
        }
        Map<Long, String> names = userNames(ids);
        List<Long> taskIds = logs.stream().map(BizTaskLog::getTaskId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> titles = new HashMap<>();
        if (!taskIds.isEmpty()) {
            taskMapper.selectBatchIds(taskIds).forEach(t -> titles.put(t.getId(), t.getTitle()));
        }
        List<TaskActivityVO> list = new ArrayList<>();
        for (BizTaskLog l : logs) {
            list.add(new TaskActivityVO(l.getId(), names.get(l.getUserId()), l.getAction(), l.getDetail(),
                    l.getTaskId(), titles.get(l.getTaskId()), l.getCreateTime()));
        }
        return list;
    }

    private List<DashboardTaskVO> toVOs(List<BizTask> tasks) {
        Map<Long, String> names = userNames(tasks.stream().map(BizTask::getAssigneeId).filter(Objects::nonNull).distinct().toList());
        return tasks.stream().map(t -> new DashboardTaskVO(t.getId(), t.getProjectId(), t.getTitle(), t.getPriority(),
                t.getStatus(), t.getDueDate(), t.getAssigneeId(), names.get(t.getAssigneeId()),
                t.getCompletedAt(), t.getProgressUpdatedAt())).toList();
    }

    private List<Long> clean(List<Long> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    private Map<Long, String> userNames(List<Long> ids) {
        List<Long> clean = clean(ids);
        Map<Long, String> map = new HashMap<>();
        if (clean.isEmpty()) {
            return map;
        }
        for (UserBasic u : taskMapper.selectUserBasics(clean)) {
            map.put(u.getUserId(), StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername());
        }
        return map;
    }
}