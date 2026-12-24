package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.api.common.UserBasic;
import com.company.admin.api.task.ProgressRollupApi;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.task.domain.BizIteration;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskComment;
import com.company.admin.task.domain.BizTaskDependency;
import com.company.admin.task.domain.BizTaskIterationBinding;
import com.company.admin.task.domain.BizTaskLog;
import com.company.admin.task.domain.BizTaskProgressLog;
import com.company.admin.task.dto.TaskDto;
import com.company.admin.task.mapper.BizIterationMapper;
import com.company.admin.task.mapper.BizTaskCommentMapper;
import com.company.admin.task.mapper.BizTaskDependencyMapper;
import com.company.admin.task.mapper.BizTaskIterationBindingMapper;
import com.company.admin.task.mapper.BizTaskLogMapper;
import com.company.admin.task.mapper.BizTaskMapper;
import com.company.admin.task.mapper.BizTaskProgressLogMapper;
import com.company.admin.task.mapper.TaskRefMapper;
import com.company.admin.task.service.TaskService;
import com.company.admin.task.service.WeightCalculator;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 任务服务实现。
 */
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private static final Set<String> STATUSES = Set.of("TODO", "IN_PROGRESS", "TESTING", "DONE");
    private static final Set<String> PRIORITIES = Set.of("URGENT", "HIGH", "MEDIUM", "LOW");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/M/d"),
            DateTimeFormatter.ofPattern("yyyy.M.d"),
            DateTimeFormatter.ofPattern("yyyyMMdd")
    };

    private final BizTaskMapper taskMapper;
    private final BizTaskCommentMapper commentMapper;
    private final BizTaskLogMapper logMapper;
    private final BizTaskProgressLogMapper progressLogMapper;
    private final BizTaskIterationBindingMapper bindingMapper;
    private final BizIterationMapper iterationMapper;
    private final BizTaskDependencyMapper dependencyMapper;
    private final TaskRefMapper refMapper;
    private final WeightCalculator calculator;
    private final ProgressRollupApi progressRollupApi;

    // ==================== 查询 ====================

    @Override
    public PageResult<BizTask> page(TaskDto.TaskQuery query) {
        Page<BizTask> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<BizTask> result = taskMapper.selectTaskPage(page, query);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    @Override
    public BizTask detail(Long id) {
        BizTask task = taskMapper.selectById(id);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        BizTask req = new BizTask();
        req.setProjectId(task.getProjectId());
        // 用分页查询补齐展示名
        TaskDto.TaskQuery q = new TaskDto.TaskQuery();
        q.setProjectId(task.getProjectId());
        q.setKeyword(null);
        return fillSingle(task);
    }

    private BizTask fillSingle(BizTask task) {
        if (task == null) {
            return null;
        }
        if (task.getAssigneeId() != null) {
            task.setAssigneeName(taskMapper.selectNickname(task.getAssigneeId()));
        }
        return task;
    }

    // ==================== CRUD ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TaskDto.TaskSaveReq req) {
        validateBase(req, null);
        BizTask task = new BizTask();
        applySaveReq(task, req);
        task.setProjectId(req.getProjectId());
        task.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        task.setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : "TODO");
        if (!STATUSES.contains(task.getStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法任务状态: " + task.getStatus());
        }
        String priority = StringUtils.hasText(req.getPriority()) ? req.getPriority() : "MEDIUM";
        if (!PRIORITIES.contains(priority)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法优先级: " + priority);
        }
        task.setPriority(priority);
        BigDecimal progress = req.getProgress() == null ? BigDecimal.ZERO : req.getProgress();
        if (progress.compareTo(BigDecimal.ZERO) < 0 || progress.compareTo(HUNDRED) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "进度必须在 0~100 之间");
        }
        if ("DONE".equals(task.getStatus())) {
            progress = HUNDRED;
            task.setCompletedAt(LocalDateTime.now());
        }
        task.setProgress(progress);
        task.setVersion(0);
        task.setDelFlag(0);
        task.setWeight(calculator.taskWeight(task).setScale(2, RoundingMode.HALF_UP));
        task.setProgressUpdatedAt(LocalDateTime.now());
        taskMapper.insert(task);

        if (req.getIterationId() != null) {
            bindIteration(task.getId(), req.getIterationId(), BigDecimal.ZERO);
        }
        writeLog(task.getId(), "CREATE", "创建任务：" + task.getTitle());
        progressRollupApi.refreshProject(task.getProjectId());
        return task.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TaskDto.TaskSaveReq req) {
        BizTask exist = taskMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        checkIterationEditable(exist.getIterationId());
        req.setProjectId(exist.getProjectId());
        validateBase(req, id);

        BizTask update = new BizTask();
        update.setId(id);
        applySaveReq(update, req);
        String newStatus = StringUtils.hasText(req.getStatus()) ? req.getStatus() : exist.getStatus();
        if (!STATUSES.contains(newStatus)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法任务状态: " + newStatus);
        }
        update.setStatus(newStatus);
        String priority = StringUtils.hasText(req.getPriority()) ? req.getPriority() : exist.getPriority();
        if (!PRIORITIES.contains(priority)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法优先级: " + priority);
        }
        update.setPriority(priority);
        BigDecimal progress;
        if (req.getProgress() != null) {
            progress = req.getProgress();
        } else if ("DONE".equals(newStatus)) {
            progress = HUNDRED;
        } else {
            progress = exist.getProgress();
        }
        if (progress.compareTo(BigDecimal.ZERO) < 0 || progress.compareTo(HUNDRED) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "进度必须在 0~100 之间");
        }
        if ("DONE".equals(newStatus)) {
            progress = HUNDRED;
            if (!"DONE".equals(exist.getStatus())) {
                update.setCompletedAt(LocalDateTime.now());
            }
        } else if ("DONE".equals(exist.getStatus())) {
            update.setCompletedAt(null);
        }
        update.setProgress(progress);
        BigDecimal estimated = req.getEstimatedHours() != null ? req.getEstimatedHours() : exist.getEstimatedHours();
        BigDecimal coeffHours = estimated == null ? new BigDecimal("0.50") : estimated;
        BizTask weightCalc = new BizTask();
        weightCalc.setEstimatedHours(coeffHours);
        weightCalc.setPriority(priority);
        update.setWeight(calculator.taskWeight(weightCalc).setScale(2, RoundingMode.HALF_UP));
        taskMapper.updateById(update);

        // 迭代绑定处理
        Long oldIter = exist.getIterationId();
        Long newIter = req.getIterationId();
        if (!Objects.equals(oldIter, newIter)) {
            if (newIter != null) {
                bindIteration(id, newIter, BigDecimal.ZERO);
            } else {
                unbindIteration(id);
            }
        }
        writeLog(id, "UPDATE", "编辑任务：" + req.getTitle());
        progressRollupApi.refreshProject(exist.getProjectId());
        Long oldProject = exist.getProjectId();
        if (oldIter != null) {
            progressRollupApi.refreshProject(oldProject);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        BizTask task = taskMapper.selectById(id);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        checkIterationEditable(task.getIterationId());
        doDelete(task);
        progressRollupApi.refreshProject(task.getProjectId());
    }

    private void doDelete(BizTask task) {
        Long id = task.getId();
        // 有子任务时一并删除子任务
        List<BizTask> children = taskMapper.selectList(new LambdaQueryWrapper<BizTask>().eq(BizTask::getParentId, id));
        for (BizTask child : children) {
            doDelete(child);
        }
        taskMapper.deleteById(id);
        bindingMapper.delete(new LambdaQueryWrapper<BizTaskIterationBinding>().eq(BizTaskIterationBinding::getTaskId, id));
        dependencyMapper.delete(new LambdaQueryWrapper<BizTaskDependency>()
                .eq(BizTaskDependency::getTaskId, id).or().eq(BizTaskDependency::getPredecessorId, id));
        writeLog(id, "DELETE", "删除任务：" + task.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batch(TaskDto.TaskBatchReq req) {
        if (req.getIds() == null || req.getIds().isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择任务");
        }
        List<BizTask> tasks = taskMapper.selectBatchIds(req.getIds());
        if (tasks.isEmpty()) {
            throw new BizException(ResultCode.DATA_NOT_EXIST);
        }
        Set<Long> projectIds = new HashSet<>();
        for (BizTask t : tasks) {
            if ("delete".equals(req.getAction())) {
                checkIterationEditable(t.getIterationId());
            } else {
                checkIterationEditable(t.getIterationId());
            }
            projectIds.add(t.getProjectId());
        }
        switch (req.getAction()) {
            case "status" -> {
                if (!STATUSES.contains(req.getValue())) {
                    throw new BizException(ResultCode.PARAM_ERROR, "非法任务状态: " + req.getValue());
                }
                for (BizTask t : tasks) {
                    doChangeStatus(t, req.getValue());
                }
            }
            case "priority" -> {
                if (!PRIORITIES.contains(req.getValue())) {
                    throw new BizException(ResultCode.PARAM_ERROR, "非法优先级: " + req.getValue());
                }
                for (BizTask t : tasks) {
                    BizTask u = new BizTask();
                    u.setId(t.getId());
                    u.setPriority(req.getValue());
                    t.setPriority(req.getValue());
                    u.setWeight(calculator.taskWeight(t).setScale(2, RoundingMode.HALF_UP));
                    taskMapper.updateById(u);
                    writeLog(t.getId(), "UPDATE", "批量修改优先级为 " + req.getValue());
                }
            }
            case "assignee" -> {
                Long assigneeId = req.getLongValue();
                if (assigneeId != null && assigneeId != 0 && refMapper.countUser(assigneeId) == 0) {
                    throw new BizException(ResultCode.DATA_NOT_EXIST, "指派用户不存在");
                }
                for (BizTask t : tasks) {
                    BizTask u = new BizTask();
                    u.setId(t.getId());
                    u.setAssigneeId(assigneeId == null || assigneeId == 0 ? null : assigneeId);
                    taskMapper.updateById(u);
                    writeLog(t.getId(), "ASSIGN", "批量指派任务");
                }
            }
            case "iteration" -> {
                Long iterationId = req.getLongValue();
                if (iterationId == null || iterationId == 0) {
                    for (BizTask t : tasks) {
                        unbindIteration(t.getId());
                        writeLog(t.getId(), "UPDATE", "批量移出迭代");
                    }
                } else {
                    BizIteration iter = validateIterationForBind(iterationId, tasks.get(0).getProjectId());
                    for (BizTask t : tasks) {
                        if (!Objects.equals(t.getProjectId(), iter.getProjectId())) {
                            throw new BizException(ResultCode.PARAM_ERROR, "批量任务不属于同一项目");
                        }
                        bindIteration(t.getId(), iterationId, BigDecimal.ZERO);
                        writeLog(t.getId(), "UPDATE", "批量加入迭代：" + iter.getName());
                    }
                }
            }
            case "delete" -> {
                for (BizTask t : tasks) {
                    doDelete(t);
                }
            }
            default -> throw new BizException(ResultCode.PARAM_ERROR, "不支持的操作类型: " + req.getAction());
        }
        projectIds.forEach(progressRollupApi::refreshProject);
    }

    // ==================== 状态 / 进度 / 指派 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, String status) {
        if (!STATUSES.contains(status)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法任务状态: " + status);
        }
        BizTask task = taskMapper.selectById(id);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        checkIterationEditable(task.getIterationId());
        doChangeStatus(task, status);
        progressRollupApi.refreshProject(task.getProjectId());
    }

    private void doChangeStatus(BizTask task, String status) {
        BizTask update = new BizTask();
        update.setId(task.getId());
        update.setStatus(status);
        if ("DONE".equals(status)) {
            update.setProgress(HUNDRED);
            update.setCompletedAt(LocalDateTime.now());
        } else if ("DONE".equals(task.getStatus())) {
            update.setCompletedAt(null);
        }
        taskMapper.updateById(update);
        writeLog(task.getId(), "STATUS", "状态变更：" + task.getStatus() + " → " + status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeProgress(Long id, BigDecimal progress, String remark) {
        if (progress == null || progress.compareTo(BigDecimal.ZERO) < 0 || progress.compareTo(HUNDRED) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "进度必须在 0~100 之间");
        }
        BizTask task = taskMapper.selectById(id);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        checkIterationEditable(task.getIterationId());
        BigDecimal newProgress = progress.setScale(2, RoundingMode.HALF_UP);
        BigDecimal oldProgress = task.getProgress() == null ? BigDecimal.ZERO : task.getProgress();

        BizTask update = new BizTask();
        update.setId(id);
        update.setProgress(newProgress);
        update.setProgressUpdatedAt(LocalDateTime.now());
        if (newProgress.compareTo(HUNDRED) == 0 && !"DONE".equals(task.getStatus())) {
            update.setStatus("DONE");
            update.setCompletedAt(LocalDateTime.now());
            writeLog(id, "STATUS", "进度达到 100%，任务自动完成");
        } else if (newProgress.compareTo(HUNDRED) < 0 && "DONE".equals(task.getStatus())) {
            update.setStatus("IN_PROGRESS");
            update.setCompletedAt(null);
        }
        taskMapper.updateById(update);

        BizTaskProgressLog plog = new BizTaskProgressLog();
        plog.setTaskId(id);
        plog.setUserId(LoginHelper.getUserId());
        plog.setOldProgress(oldProgress);
        plog.setNewProgress(newProgress);
        plog.setRemark(remark);
        plog.setDelFlag(0);
        progressLogMapper.insert(plog);
        writeLog(id, "PROGRESS", "进度更新：" + oldProgress + "% → " + newProgress + "%"
                + (StringUtils.hasText(remark) ? "，备注：" + remark : ""));
        progressRollupApi.refreshProject(task.getProjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, Long assigneeId) {
        BizTask task = taskMapper.selectById(id);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        checkIterationEditable(task.getIterationId());
        if (assigneeId != null && refMapper.countUser(assigneeId) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "指派用户不存在");
        }
        BizTask update = new BizTask();
        update.setId(id);
        update.setAssigneeId(assigneeId);
        taskMapper.updateById(update);
        writeLog(id, "ASSIGN", "指派任务给用户 " + assigneeId);
    }

    // ==================== 评论 / 日志 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addComment(Long taskId, String content) {
        BizException.notNull(taskMapper.selectById(taskId), ResultCode.DATA_NOT_EXIST);
        BizTaskComment c = new BizTaskComment();
        c.setTaskId(taskId);
        c.setUserId(LoginHelper.getUserId());
        c.setContent(content);
        c.setDelFlag(0);
        commentMapper.insert(c);
        writeLog(taskId, "COMMENT", "添加评论");
    }

    @Override
    public List<BizTaskComment> comments(Long taskId) {
        List<BizTaskComment> list = commentMapper.selectList(new LambdaQueryWrapper<BizTaskComment>()
                .eq(BizTaskComment::getTaskId, taskId).orderByAsc(BizTaskComment::getId));
        Map<Long, String> names = userNames(list.stream().map(BizTaskComment::getUserId).toList());
        list.forEach(c -> c.setUserName(names.get(c.getUserId())));
        return list;
    }

    @Override
    public void deleteComment(Long commentId) {
        BizTaskComment c = commentMapper.selectById(commentId);
        BizException.notNull(c, ResultCode.DATA_NOT_EXIST);
        commentMapper.deleteById(commentId);
    }

    @Override
    public List<BizTaskLog> logs(Long taskId) {
        List<BizTaskLog> list = logMapper.selectList(new LambdaQueryWrapper<BizTaskLog>()
                .eq(BizTaskLog::getTaskId, taskId).orderByDesc(BizTaskLog::getId));
        Map<Long, String> names = userNames(list.stream().map(BizTaskLog::getUserId).toList());
        list.forEach(l -> l.setUserName(names.get(l.getUserId())));
        return list;
    }

    @Override
    public List<BizTaskProgressLog> progressLogs(Long taskId) {
        List<BizTaskProgressLog> list = progressLogMapper.selectList(new LambdaQueryWrapper<BizTaskProgressLog>()
                .eq(BizTaskProgressLog::getTaskId, taskId).orderByDesc(BizTaskProgressLog::getId));
        Map<Long, String> names = userNames(list.stream().map(BizTaskProgressLog::getUserId).toList());
        list.forEach(l -> l.setUserName(names.get(l.getUserId())));
        return list;
    }

    private void writeLog(Long taskId, String action, String detail) {
        BizTaskLog log = new BizTaskLog();
        log.setTaskId(taskId);
        log.setUserId(LoginHelper.getUserId());
        log.setAction(action);
        log.setDetail(detail != null && detail.length() > 990 ? detail.substring(0, 990) : detail);
        log.setDelFlag(0);
        logMapper.insert(log);
    }

    // ==================== 甘特图 / 统计 / 我的任务 ====================

    @Override
    public List<TaskDto.GanttRow> gantt(Long projectId) {
        List<BizTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getProjectId, projectId).orderByAsc(BizTask::getId));
        if (tasks.isEmpty()) {
            return List.of();
        }
        Map<Long, BizTask> taskMap = tasks.stream().collect(Collectors.toMap(BizTask::getId, t -> t));
        Map<Long, String> names = userNames(tasks.stream().map(BizTask::getAssigneeId).toList());
        List<BizTaskDependency> deps = dependencyMapper.selectByProjectId(projectId);
        Map<Long, List<Long>> depMap = new HashMap<>();
        for (BizTaskDependency d : deps) {
            depMap.computeIfAbsent(d.getTaskId(), k -> new ArrayList<>()).add(d.getPredecessorId());
        }
        Map<Long, TaskDto.GanttRow> rowMap = new LinkedHashMap<>();
        for (BizTask t : tasks) {
            TaskDto.GanttRow row = new TaskDto.GanttRow();
            row.setId(t.getId());
            row.setTitle(t.getTitle());
            row.setParentId(t.getParentId());
            row.setStatus(t.getStatus());
            row.setPriority(t.getPriority());
            row.setProgress(t.getProgress());
            row.setStartDate(t.getStartDate());
            row.setDueDate(t.getDueDate());
            row.setAssigneeName(names.get(t.getAssigneeId()));
            row.setDependencies(depMap.getOrDefault(t.getId(), List.of()));
            row.setChildren(new ArrayList<>());
            rowMap.put(t.getId(), row);
        }
        List<TaskDto.GanttRow> roots = new ArrayList<>();
        for (BizTask t : tasks) {
            TaskDto.GanttRow row = rowMap.get(t.getId());
            Long parentId = t.getParentId();
            if (parentId != null && parentId != 0 && taskMap.containsKey(parentId) && !Objects.equals(parentId, t.getId())) {
                rowMap.get(parentId).getChildren().add(row);
            } else {
                roots.add(row);
            }
        }
        return roots;
    }

    @Override
    public Map<String, Object> stats(String dimension, Long projectId, Long iterationId, Long teamId) {
        String dim = StringUtils.hasText(dimension) ? dimension.toLowerCase() : "status";
        LambdaQueryWrapper<BizTask> wrapper = new LambdaQueryWrapper<BizTask>()
                .eq(projectId != null, BizTask::getProjectId, projectId)
                .eq(iterationId != null, BizTask::getIterationId, iterationId)
                .eq(teamId != null, BizTask::getTeamId, teamId);
        List<BizTask> tasks = taskMapper.selectList(wrapper);

        Map<String, List<BizTask>> groups = new LinkedHashMap<>();
        switch (dim) {
            case "priority" -> tasks.forEach(t -> groups.computeIfAbsent(Objects.requireNonNullElse(t.getPriority(), "NONE"), k -> new ArrayList<>()).add(t));
            case "assignee" -> tasks.forEach(t -> groups.computeIfAbsent(t.getAssigneeId() == null ? "0" : t.getAssigneeId().toString(), k -> new ArrayList<>()).add(t));
            case "module" -> tasks.forEach(t -> groups.computeIfAbsent(t.getModuleId() == null ? "0" : t.getModuleId().toString(), k -> new ArrayList<>()).add(t));
            case "team" -> tasks.forEach(t -> groups.computeIfAbsent(t.getTeamId() == null ? "0" : t.getTeamId().toString(), k -> new ArrayList<>()).add(t));
            case "iteration" -> tasks.forEach(t -> groups.computeIfAbsent(t.getIterationId() == null ? "0" : t.getIterationId().toString(), k -> new ArrayList<>()).add(t));
            default -> tasks.forEach(t -> groups.computeIfAbsent(Objects.requireNonNullElse(t.getStatus(), "NONE"), k -> new ArrayList<>()).add(t));
        }
        Map<Long, String> names = new HashMap<>();
        if ("assignee".equals(dim) || "iteration".equals(dim) || "module".equals(dim) || "team".equals(dim)) {
            List<Long> assignees = tasks.stream().map(BizTask::getAssigneeId).filter(Objects::nonNull).toList();
            names.putAll(userNames(assignees));
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<BizTask>> e : groups.entrySet()) {
            List<BizTask> groupTasks = e.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            String key = e.getKey();
            row.put("key", key);
            row.put("name", groupLabel(dim, key, groupTasks, names));
            row.put("taskCount", groupTasks.size());
            row.put("completedCount", WeightCalculator.completedCount(groupTasks));
            BigDecimal[] hours = calculator.hoursSummary(groupTasks);
            row.put("totalHours", hours[0]);
            row.put("completedHours", hours[1]);
            row.put("weightedProgress", calculator.weightedProgress(groupTasks));
            BigDecimal countProgress = groupTasks.isEmpty() ? BigDecimal.ZERO
                    : new BigDecimal(WeightCalculator.completedCount(groupTasks))
                    .multiply(HUNDRED).divide(new BigDecimal(groupTasks.size()), 2, RoundingMode.HALF_UP);
            row.put("countProgress", countProgress);
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dimension", dim);
        result.put("rows", rows);
        return result;
    }

    private String groupLabel(String dim, String key, List<BizTask> groupTasks, Map<Long, String> names) {
        if ("assignee".equals(dim)) {
            Long id = Long.valueOf(key);
            return id == 0L ? "未指派" : names.getOrDefault(id, "用户" + id);
        }
        if ("iteration".equals(dim)) {
            Long id = Long.valueOf(key);
            if (id == 0L) {
                return "未分配迭代";
            }
            BizIteration iter = iterationMapper.selectById(id);
            return iter != null ? iter.getName() : "迭代" + id;
        }
        if ("module".equals(dim) || "team".equals(dim)) {
            return "0".equals(key) ? ("module".equals(dim) ? "未分类模块" : "未分配团队") : key;
        }
        return key;
    }

    @Override
    public List<BizTask> myPending(int limit) {
        TaskDto.TaskQuery q = new TaskDto.TaskQuery();
        q.setAssigneeId(LoginHelper.getUserId());
        q.setNotDone(true);
        Page<BizTask> page = new Page<>(1, Math.max(1, Math.min(limit, 50)));
        return taskMapper.selectTaskPage(page, q).getRecords();
    }

    @Override
    public List<BizTask> listByIteration(Long iterationId) {
        return taskMapper.selectList(new LambdaQueryWrapper<BizTask>()
                .eq(BizTask::getIterationId, iterationId).orderByAsc(BizTask::getId));
    }

    // ==================== Excel 导入 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(MultipartFile file, Long projectId) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择文件");
        }
        if (refMapper.countProject(projectId) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        int success = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "Excel 中没有工作表");
            }
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "Excel 表头为空");
            }
            Map<String, Integer> col = new HashMap<>();
            for (Cell cell : header) {
                String name = cellToString(cell);
                if (name != null) {
                    col.put(name.trim(), cell.getColumnIndex());
                }
            }
            Integer titleCol = firstCol(col, "标题", "任务标题", "title");
            if (titleCol == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "Excel 缺少“标题”列");
            }
            Integer descCol = firstCol(col, "描述", "任务描述", "description");
            Integer priorityCol = firstCol(col, "优先级", "priority");
            Integer hoursCol = firstCol(col, "预估工时", "计划工时", "工时", "estimatedHours");
            Integer startCol = firstCol(col, "开始日期", "startDate");
            Integer dueCol = firstCol(col, "截止日期", "结束日期", "dueDate");
            Integer assigneeCol = firstCol(col, "负责人", "assignee");

            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String title = colValue(row, titleCol);
                if (!StringUtils.hasText(title)) {
                    continue;
                }
                try {
                    TaskDto.TaskSaveReq req = new TaskDto.TaskSaveReq();
                    req.setProjectId(projectId);
                    req.setTitle(title.trim());
                    req.setDescription(colValue(row, descCol));
                    String priority = colValue(row, priorityCol);
                    req.setPriority(priority != null ? priority.trim().toUpperCase() : "MEDIUM");
                    String hours = colValue(row, hoursCol);
                    if (StringUtils.hasText(hours)) {
                        req.setEstimatedHours(new BigDecimal(hours.trim()));
                    }
                    req.setStartDate(parseDate(row, startCol));
                    req.setDueDate(parseDate(row, dueCol));
                    // 负责人列：支持填用户名/nickname/数字 userId
                    String assignee = colValue(row, assigneeCol);
                    if (StringUtils.hasText(assignee)) {
                        req.setAssigneeId(resolveAssignee(assignee.trim()));
                    }
                    create(req);
                    success++;
                } catch (Exception ex) {
                    failed++;
                    errors.add("第" + (i + 1) + "行：" + ex.getMessage());
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ResultCode.PARAM_ERROR, "Excel 解析失败：" + e.getMessage());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("failed", failed);
        result.put("errors", errors);
        return result;
    }

    private Long resolveAssignee(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            long id = Long.parseLong(text);
            return refMapper.countUser(id) > 0 ? id : null;
        } catch (NumberFormatException ignored) {
            // 按用户名/昵称查找
        }
        List<Long> ids = refMapper.findUserIdsByKeyword(text);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private Integer firstCol(Map<String, Integer> col, String... names) {
        for (String n : names) {
            if (col.containsKey(n)) {
                return col.get(n);
            }
        }
        return null;
    }

    private String cellToString(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue();
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf(cell.getNumericCellValue());
        }
        return null;
    }

    private String colValue(Row row, Integer col) {
        if (col == null) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield cell.getLocalDateTimeCellValue().toLocalDate().toString();
                }
                yield new BigDecimal(String.valueOf(cell.getNumericCellValue())).stripTrailingZeros().toPlainString();
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> cell.getCellFormula();
            default -> null;
        };
    }

    private LocalDate parseDate(Row row, Integer col) {
        if (col == null) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        String text = colValue(row, col);
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.length() > 10) {
            trimmed = trimmed.substring(0, 10);
        }
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(trimmed, f);
            } catch (Exception ignored) {
                // try next
            }
        }
        return null;
    }

    // ==================== 内部校验 / 工具 ====================

    private void validateBase(TaskDto.TaskSaveReq req, Long taskId) {
        if (req.getProjectId() == null || refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        if (!StringUtils.hasText(req.getTitle())) {
            throw new BizException(ResultCode.PARAM_ERROR, "任务标题不能为空");
        }
        if (req.getModuleId() != null) {
            if (refMapper.countModuleInProject(req.getProjectId(), req.getModuleId()) == 0) {
                throw new BizException(ResultCode.PARAM_ERROR, "所选模块不属于当前项目");
            }
            if (refMapper.countModuleChildren(req.getModuleId()) > 0) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "任务只能归属末级模块，请选择最末级模块");
            }
        }
        if (req.getMilestoneId() != null && refMapper.countMilestoneInProject(req.getProjectId(), req.getMilestoneId()) == 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "所选里程碑不属于当前项目");
        }
        if (req.getAssigneeId() != null && refMapper.countUser(req.getAssigneeId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "负责人不存在");
        }
        if (req.getTeamId() != null && refMapper.countTeam(req.getTeamId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "团队不存在");
        }
        if (req.getIterationId() != null) {
            validateIterationForBind(req.getIterationId(), req.getProjectId());
        }
        if (req.getParentId() != null && req.getParentId() != 0) {
            if (Objects.equals(req.getParentId(), taskId)) {
                throw new BizException(ResultCode.PARAM_ERROR, "父任务不能是自身");
            }
            BizTask parent = taskMapper.selectById(req.getParentId());
            BizException.notNull(parent, ResultCode.DATA_NOT_EXIST);
            if (!Objects.equals(parent.getProjectId(), req.getProjectId())) {
                throw new BizException(ResultCode.PARAM_ERROR, "父任务不属于当前项目");
            }
        }
        if (req.getStartDate() != null && req.getDueDate() != null && req.getStartDate().isAfter(req.getDueDate())) {
            throw new BizException(ResultCode.PARAM_ERROR, "截止日期不能早于开始日期");
        }
        if (req.getEstimatedHours() != null && req.getEstimatedHours().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "预估工时不能为负数");
        }
    }

    private void applySaveReq(BizTask task, TaskDto.TaskSaveReq req) {
        task.setMilestoneId(req.getMilestoneId());
        task.setModuleId(req.getModuleId());
        task.setPhase(req.getPhase());
        task.setTitle(req.getTitle());
        task.setDescription(req.getDescription());
        task.setAssigneeId(req.getAssigneeId());
        task.setTeamId(req.getTeamId());
        task.setEstimatedHours(req.getEstimatedHours());
        task.setActualHours(req.getActualHours());
        task.setStartDate(req.getStartDate());
        task.setDueDate(req.getDueDate());
        task.setIterationId(req.getIterationId());
    }

    private BizIteration validateIterationForBind(Long iterationId, Long projectId) {
        BizIteration iter = iterationMapper.selectById(iterationId);
        BizException.notNull(iter, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(iter.getProjectId(), projectId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "迭代不属于当前项目");
        }
        if ("ended".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "已结案的迭代不能继续绑定任务");
        }
        return iter;
    }

    private void checkIterationEditable(Long iterationId) {
        if (iterationId == null) {
            return;
        }
        String status = refMapper.selectIterationStatus(iterationId);
        if ("ended".equals(status)) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "任务已结案（所在迭代已结束），不可修改");
        }
    }

    private void bindIteration(Long taskId, Long iterationId, BigDecimal plannedProgress) {
        BizTaskIterationBinding exist = bindingMapper.selectOne(new LambdaQueryWrapper<BizTaskIterationBinding>()
                .eq(BizTaskIterationBinding::getTaskId, taskId).last("LIMIT 1"));
        if (exist != null) {
            if (!Objects.equals(exist.getIterationId(), iterationId)) {
                BizTaskIterationBinding update = new BizTaskIterationBinding();
                update.setId(exist.getId());
                update.setIterationId(iterationId);
                update.setPlannedProgress(plannedProgress == null ? BigDecimal.ZERO : plannedProgress);
                bindingMapper.updateById(update);
            }
        } else {
            BizTaskIterationBinding binding = new BizTaskIterationBinding();
            binding.setTaskId(taskId);
            binding.setIterationId(iterationId);
            binding.setPlannedProgress(plannedProgress == null ? BigDecimal.ZERO : plannedProgress);
            binding.setDelFlag(0);
            bindingMapper.insert(binding);
        }
        BizTask update = new BizTask();
        update.setId(taskId);
        update.setIterationId(iterationId);
        taskMapper.updateById(update);
    }

    private void unbindIteration(Long taskId) {
        bindingMapper.delete(new LambdaQueryWrapper<BizTaskIterationBinding>().eq(BizTaskIterationBinding::getTaskId, taskId));
        BizTask update = new BizTask();
        update.setId(taskId);
        update.setIterationId(null);
        taskMapper.updateById(update);
    }

    private Map<Long, String> userNames(List<Long> ids) {
        List<Long> clean = ids.stream().filter(Objects::nonNull).distinct().toList();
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