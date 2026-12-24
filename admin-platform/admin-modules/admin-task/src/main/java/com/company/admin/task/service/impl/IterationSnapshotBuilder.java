package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.task.domain.BizIterationTaskBaseline;
import com.company.admin.task.domain.BizIterationTaskCloseSnapshot;
import com.company.admin.task.domain.BizIterationProgressSnapshot;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskIterationBinding;
import com.company.admin.task.mapper.BizIterationProgressSnapshotMapper;
import com.company.admin.task.mapper.BizIterationTaskBaselineMapper;
import com.company.admin.task.mapper.BizIterationTaskCloseSnapshotMapper;
import com.company.admin.task.mapper.BizTaskIterationBindingMapper;
import com.company.admin.task.mapper.BizTaskMapper;
import com.company.admin.task.mapper.RollupMapper;
import com.company.admin.task.service.WeightCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 迭代基线 / 结案快照 / 进度维度快照生成器。
 */
@Component
@RequiredArgsConstructor
public class IterationSnapshotBuilder {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BizTaskMapper taskMapper;
    private final BizTaskIterationBindingMapper bindingMapper;
    private final BizIterationTaskBaselineMapper baselineMapper;
    private final BizIterationTaskCloseSnapshotMapper closeMapper;
    private final BizIterationProgressSnapshotMapper progressSnapshotMapper;
    private final RollupMapper rollupMapper;
    private final WeightCalculator calculator;

    public List<BizTask> boundTasks(Long iterationId) {
        return taskMapper.selectList(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getIterationId, iterationId).orderByAsc(BizTask::getId));
    }

    public Map<Long, BizTaskIterationBinding> bindings(Long iterationId) {
        List<BizTaskIterationBinding> list = bindingMapper.selectList(new LambdaQueryWrapper<BizTaskIterationBinding>()
                .eq(BizTaskIterationBinding::getIterationId, iterationId));
        Map<Long, BizTaskIterationBinding> map = new HashMap<>();
        list.forEach(b -> map.put(b.getTaskId(), b));
        return map;
    }

    // ==================== 基线（发布时） ====================

    public List<BizIterationTaskBaseline> createBaseline(Long iterationId, Long projectId) {
        baselineMapper.delete(new LambdaQueryWrapper<BizIterationTaskBaseline>()
                .eq(BizIterationTaskBaseline::getIterationId, iterationId));
        List<BizTask> tasks = boundTasks(iterationId);
        Map<Long, BizTaskIterationBinding> bindingMap = bindings(iterationId);
        List<BizIterationTaskBaseline> list = new ArrayList<>();
        for (BizTask t : tasks) {
            BizIterationTaskBaseline b = new BizIterationTaskBaseline();
            b.setIterationId(iterationId);
            b.setTaskId(t.getId());
            b.setTitle(t.getTitle());
            b.setStatus(t.getStatus());
            b.setPriority(t.getPriority());
            b.setProgress(t.getProgress());
            b.setEstimatedHours(t.getEstimatedHours());
            b.setActualHours(t.getActualHours());
            b.setWeight(calculator.taskWeight(t).setScale(2, RoundingMode.HALF_UP));
            BizTaskIterationBinding binding = bindingMap.get(t.getId());
            b.setPlannedProgress(binding != null && binding.getPlannedProgress() != null
                    ? binding.getPlannedProgress() : BigDecimal.ZERO);
            b.setAssigneeId(t.getAssigneeId());
            b.setDelFlag(0);
            baselineMapper.insert(b);
            list.add(b);
        }
        return list;
    }

    public Map<Long, BizIterationTaskBaseline> baselineMap(Long iterationId) {
        List<BizIterationTaskBaseline> list = baselineMapper.selectList(new LambdaQueryWrapper<BizIterationTaskBaseline>()
                .eq(BizIterationTaskBaseline::getIterationId, iterationId));
        Map<Long, BizIterationTaskBaseline> map = new HashMap<>();
        list.forEach(b -> map.put(b.getTaskId(), b));
        return map;
    }

    // ==================== 结案快照（结案时） ====================

    public List<BizIterationTaskCloseSnapshot> createCloseSnapshot(Long iterationId) {
        closeMapper.delete(new LambdaQueryWrapper<BizIterationTaskCloseSnapshot>()
                .eq(BizIterationTaskCloseSnapshot::getIterationId, iterationId));
        List<BizTask> tasks = boundTasks(iterationId);
        List<BizIterationTaskCloseSnapshot> list = new ArrayList<>();
        for (BizTask t : tasks) {
            BizIterationTaskCloseSnapshot s = new BizIterationTaskCloseSnapshot();
            s.setIterationId(iterationId);
            s.setTaskId(t.getId());
            s.setTitle(t.getTitle());
            s.setStatus(t.getStatus());
            s.setPriority(t.getPriority());
            s.setProgress(t.getProgress());
            s.setEstimatedHours(t.getEstimatedHours());
            s.setActualHours(t.getActualHours());
            s.setWeight(calculator.taskWeight(t).setScale(2, RoundingMode.HALF_UP));
            s.setAssigneeId(t.getAssigneeId());
            s.setDelFlag(0);
            closeMapper.insert(s);
            list.add(s);
        }
        return list;
    }

    // ==================== 进度维度快照 ====================

    /**
     * 生成 START 或 END 维度快照。
     *
     * @param baseline 任务基线 Map（用于 plannedProgress 与识别"基线后新增"任务）
     * @param startMap 已有 START 快照（END 时用于回填 startProgress / baselineProgress），START 时传 null
     */
    public List<BizIterationProgressSnapshot> writeProgressSnapshots(Long iterationId, Long projectId,
                                                                     List<BizTask> tasks, String snapshotType,
                                                                     Map<Long, BizIterationTaskBaseline> baseline,
                                                                     Map<String, BizIterationProgressSnapshot> startMap) {
        boolean isStart = "START".equals(snapshotType);
        if (isStart) {
            progressSnapshotMapper.delete(new LambdaQueryWrapper<BizIterationProgressSnapshot>()
                    .eq(BizIterationProgressSnapshot::getIterationId, iterationId)
                    .eq(BizIterationProgressSnapshot::getSnapshotType, snapshotType));
        } else {
            progressSnapshotMapper.delete(new LambdaQueryWrapper<BizIterationProgressSnapshot>()
                    .eq(BizIterationProgressSnapshot::getIterationId, iterationId)
                    .eq(BizIterationProgressSnapshot::getSnapshotType, snapshotType));
        }

        Map<Long, ModuleInfo> moduleMap = new HashMap<>();
        for (Map<String, Object> row : rollupMapper.selectModules(projectId)) {
            ModuleInfo info = new ModuleInfo();
            info.id = toLong(row.get("id"));
            info.parentId = toLong(row.get("parent_id"));
            info.level = row.get("level") == null ? 1 : Integer.parseInt(row.get("level").toString());
            info.name = row.get("name") == null ? "" : row.get("name").toString();
            if (info.id != null) {
                moduleMap.put(info.id, info);
            }
        }

        Map<String, Group> groups = new LinkedHashMap<>();
        // 1. PROJECT
        addGroup(groups, "PROJECT", "PROJECT", null, null, tasks);
        // 2. PHASE
        for (BizTask t : tasks) {
            String phase = StringUtils.hasText(t.getPhase()) ? t.getPhase() : "未分期";
            addGroup(groups, "PHASE", phase, "PROJECT", null, List.of(t));
        }
        // 3. 模块层级 LEVEL1 / LEVEL2 / LEVEL3 / LEAF
        for (BizTask t : tasks) {
            if (t.getModuleId() == null || !moduleMap.containsKey(t.getModuleId())) {
                addGroup(groups, "LEAF", "未分类", null, null, List.of(t));
                continue;
            }
            List<ModuleInfo> chain = new ArrayList<>();
            ModuleInfo cur = moduleMap.get(t.getModuleId());
            int guard = 0;
            while (cur != null && guard++ < 10) {
                chain.add(0, cur);
                cur = cur.parentId == null ? null : moduleMap.get(cur.parentId);
            }
            String parent = "PROJECT";
            for (int i = 0; i < chain.size(); i++) {
                ModuleInfo m = chain.get(i);
                int level = i + 1;
                String type = level >= 4 ? "LEAF" : "LEVEL" + level;
                addGroup(groups, type, m.name, parent, null, List.of(t));
                parent = m.name;
            }
            if (chain.size() < 4) {
                // 叶子节点层级不足 4 时，把最末节点同时作为 LEAF 归类
                ModuleInfo leaf = chain.get(chain.size() - 1);
                String leafParent = chain.size() >= 2 ? chain.get(chain.size() - 2).name : "PROJECT";
                addGroup(groups, "LEAF", leaf.name, leafParent, null, List.of(t));
            }
        }
        // 4. TASK
        for (BizTask t : tasks) {
            String leafName = "未分类";
            if (t.getModuleId() != null && moduleMap.containsKey(t.getModuleId())) {
                leafName = moduleMap.get(t.getModuleId()).name;
            }
            addGroup(groups, "TASK", t.getTitle(), leafName, t.getId(), List.of(t));
        }

        List<BizIterationProgressSnapshot> rows = new ArrayList<>();
        for (Group g : groups.values()) {
            BigDecimal actual = calculator.weightedProgress(g.tasks);
            BigDecimal planned = calculator.weightedProgress(g.tasks, t -> {
                BizIterationTaskBaseline b = baseline.get(t.getId());
                if (b != null) {
                    return b.getPlannedProgress() == null ? BigDecimal.ZERO : b.getPlannedProgress();
                }
                if (isStart) {
                    return BigDecimal.ZERO;
                }
                // 基线之后新增的任务，结案时计划进度视为 100%
                return HUNDRED;
            });
            int total = g.tasks.size();
            int completed = WeightCalculator.completedCount(g.tasks);
            BigDecimal countProgress = total == 0 ? BigDecimal.ZERO
                    : new BigDecimal(completed).multiply(HUNDRED).divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);
            BigDecimal[] hours = calculator.hoursSummary(g.tasks);

            BizIterationProgressSnapshot row = new BizIterationProgressSnapshot();
            row.setIterationId(iterationId);
            row.setSnapshotType(snapshotType);
            row.setDimensionType(g.type);
            row.setDimensionValue(g.value);
            row.setParentDimension(g.parent);
            row.setTaskCount(total);
            row.setCompletedCount(completed);
            row.setEstimatedHours(hours[0]);
            row.setActualHours(hours[1]);
            row.setCountProgress(countProgress);
            row.setPlannedProgress(planned);
            row.setTaskId(g.taskId);
            BizIterationProgressSnapshot startRow = startMap == null ? null : startMap.get(g.key());
            if (isStart) {
                row.setStartProgress(actual);
                row.setActualProgress(actual);
                row.setBaselineProgress(actual);
                row.setEndProgress(null);
            } else {
                if (startRow != null) {
                    row.setStartProgress(startRow.getActualProgress());
                    row.setBaselineProgress(startRow.getActualProgress());
                }
                row.setActualProgress(actual);
                row.setEndProgress(actual);
            }
            row.setDelFlag(0);
            progressSnapshotMapper.insert(row);
            rows.add(row);
        }
        return rows;
    }

    public Map<String, BizIterationProgressSnapshot> snapshotMap(Long iterationId, String snapshotType) {
        List<BizIterationProgressSnapshot> list = progressSnapshotMapper.selectList(
                new LambdaQueryWrapper<BizIterationProgressSnapshot>()
                        .eq(BizIterationProgressSnapshot::getIterationId, iterationId)
                        .eq(BizIterationProgressSnapshot::getSnapshotType, snapshotType));
        Map<String, BizIterationProgressSnapshot> map = new HashMap<>();
        for (BizIterationProgressSnapshot s : list) {
            map.put(snapshotKey(s.getDimensionType(), s.getDimensionValue(), s.getTaskId()), s);
        }
        return map;
    }

    public void deleteSnapshots(Long iterationId) {
        baselineMapper.delete(new LambdaQueryWrapper<BizIterationTaskBaseline>()
                .eq(BizIterationTaskBaseline::getIterationId, iterationId));
        closeMapper.delete(new LambdaQueryWrapper<BizIterationTaskCloseSnapshot>()
                .eq(BizIterationTaskCloseSnapshot::getIterationId, iterationId));
        progressSnapshotMapper.delete(new LambdaQueryWrapper<BizIterationProgressSnapshot>()
                .eq(BizIterationProgressSnapshot::getIterationId, iterationId));
    }

    public void deleteBaselineAndProgress(Long iterationId) {
        baselineMapper.delete(new LambdaQueryWrapper<BizIterationTaskBaseline>()
                .eq(BizIterationTaskBaseline::getIterationId, iterationId));
        progressSnapshotMapper.delete(new LambdaQueryWrapper<BizIterationProgressSnapshot>()
                .eq(BizIterationProgressSnapshot::getIterationId, iterationId));
    }

    private void addGroup(Map<String, Group> groups, String type, String value, String parent, Long taskId, List<BizTask> tasks) {
        String key = snapshotKey(type, value, taskId);
        Group g = groups.computeIfAbsent(key, k -> {
            Group ng = new Group();
            ng.type = type;
            ng.value = value;
            ng.parent = parent;
            ng.taskId = taskId;
            ng.tasks = new ArrayList<>();
            return ng;
        });
        // 任务型维度与叶子模块维度去重：同一任务只统计一次
        for (BizTask t : tasks) {
            if (!g.tasks.contains(t)) {
                g.tasks.add(t);
            }
        }
    }

    private String snapshotKey(String type, String value, Long taskId) {
        return type + "|" + value + "|" + (taskId == null ? "" : taskId);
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

    private static class ModuleInfo {
        private Long id;
        private Long parentId;
        private int level;
        private String name;
    }

    private static class Group {
        private String type;
        private String value;
        private String parent;
        private Long taskId;
        private List<BizTask> tasks;

        private String key() {
            return type + "|" + value + "|" + (taskId == null ? "" : taskId);
        }
    }
}