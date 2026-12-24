package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.api.task.ProgressRollupApi;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.mapper.BizTaskMapper;
import com.company.admin.task.mapper.RollupMapper;
import com.company.admin.task.service.WeightCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 项目进度汇总实现：项目 / 里程碑 / 模块树（自底向上包含子模块任务）。
 */
@Service
@RequiredArgsConstructor
public class ProgressRollupApiImpl implements ProgressRollupApi {

    private final BizTaskMapper taskMapper;
    private final RollupMapper rollupMapper;
    private final WeightCalculator calculator;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshProject(Long projectId) {
        if (projectId == null) {
            return;
        }
        List<BizTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getProjectId, projectId));
        // 1. 项目
        Stats projectStats = calc(tasks);
        rollupMapper.updateProject(projectId, projectStats.progress, projectStats.totalTasks,
                projectStats.completedTasks, projectStats.totalHours, projectStats.completedHours);

        // 2. 里程碑
        List<Long> milestoneIds = rollupMapper.selectMilestoneIds(projectId);
        for (Long msId : milestoneIds) {
            List<BizTask> msTasks = tasks.stream()
                    .filter(t -> Objects.equals(t.getMilestoneId(), msId)).toList();
            Stats s = calc(msTasks);
            rollupMapper.updateMilestone(msId, s.progress, s.totalTasks, s.completedTasks, s.totalHours, s.completedHours);
        }

        // 3. 模块树
        List<Map<String, Object>> modules = rollupMapper.selectModules(projectId);
        if (modules.isEmpty()) {
            return;
        }
        Map<Long, List<Long>> children = new HashMap<>();
        Map<Long, List<BizTask>> tasksByModule = new HashMap<>();
        for (BizTask t : tasks) {
            if (t.getModuleId() != null) {
                tasksByModule.computeIfAbsent(t.getModuleId(), k -> new ArrayList<>()).add(t);
            }
        }
        for (Map<String, Object> row : modules) {
            Long id = toLong(row.get("id"));
            Long parentId = toLong(row.get("parent_id"));
            if (id == null) {
                continue;
            }
            children.computeIfAbsent(parentId == null ? 0L : parentId, k -> new ArrayList<>()).add(id);
        }
        Map<Long, List<BizTask>> subtreeCache = new HashMap<>();
        for (Map<String, Object> row : modules) {
            Long id = toLong(row.get("id"));
            if (id == null) {
                continue;
            }
            List<BizTask> subtree = collect(id, children, tasksByModule, subtreeCache);
            Stats s = calc(subtree);
            rollupMapper.updateModule(id, s.progress, s.totalTasks, s.completedTasks, s.totalHours, s.completedHours);
        }
    }

    private List<BizTask> collect(Long moduleId, Map<Long, List<Long>> children,
                                  Map<Long, List<BizTask>> tasksByModule, Map<Long, List<BizTask>> cache) {
        List<BizTask> cached = cache.get(moduleId);
        if (cached != null) {
            return cached;
        }
        List<BizTask> list = new ArrayList<>(tasksByModule.getOrDefault(moduleId, List.of()));
        for (Long child : children.getOrDefault(moduleId, List.of())) {
            list.addAll(collect(child, children, tasksByModule, cache));
        }
        cache.put(moduleId, list);
        return list;
    }

    private Stats calc(List<BizTask> tasks) {
        Stats s = new Stats();
        s.totalTasks = tasks.size();
        s.completedTasks = WeightCalculator.completedCount(tasks);
        s.progress = calculator.weightedProgress(tasks);
        BigDecimal[] hours = calculator.hoursSummary(tasks);
        s.totalHours = hours[0];
        s.completedHours = hours[1];
        return s;
    }

    private Long toLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.valueOf(v.toString());
    }

    private static class Stats {
        private BigDecimal progress = BigDecimal.ZERO;
        private int totalTasks;
        private int completedTasks;
        private BigDecimal totalHours = BigDecimal.ZERO;
        private BigDecimal completedHours = BigDecimal.ZERO;
    }
}