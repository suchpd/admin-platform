package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.api.common.UserBasic;
import com.company.admin.api.task.ProgressRollupApi;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.task.domain.BizIteration;
import com.company.admin.task.domain.BizIterationProgressSnapshot;
import com.company.admin.task.domain.BizIterationTaskBaseline;
import com.company.admin.task.domain.BizIterationTaskCloseSnapshot;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskIterationBinding;
import com.company.admin.task.dto.IterationDto;
import com.company.admin.task.mapper.BizIterationMapper;
import com.company.admin.task.mapper.BizIterationProgressSnapshotMapper;
import com.company.admin.task.mapper.BizIterationTaskBaselineMapper;
import com.company.admin.task.mapper.BizIterationTaskCloseSnapshotMapper;
import com.company.admin.task.mapper.BizTaskIterationBindingMapper;
import com.company.admin.task.mapper.BizTaskMapper;
import com.company.admin.task.mapper.TaskRefMapper;
import com.company.admin.task.service.IterationService;
import com.company.admin.task.service.WeightCalculator;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 迭代服务实现。
 */
@Service
@RequiredArgsConstructor
public class IterationServiceImpl implements IterationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BizIterationMapper iterationMapper;
    private final BizTaskMapper taskMapper;
    private final BizTaskIterationBindingMapper bindingMapper;
    private final BizIterationProgressSnapshotMapper progressSnapshotMapper;
    private final BizIterationTaskBaselineMapper baselineMapper;
    private final BizIterationTaskCloseSnapshotMapper closeMapper;
    private final TaskRefMapper refMapper;
    private final IterationSnapshotBuilder snapshotBuilder;
    private final WeightCalculator calculator;
    private final ProgressRollupApi progressRollupApi;

    // ==================== 基础 CRUD ====================

    @Override
    public PageResult<BizIteration> page(IterationDto.IterationQuery query) {
        Page<BizIteration> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizIteration> wrapper = new LambdaQueryWrapper<BizIteration>()
                .eq(query.getProjectId() != null, BizIteration::getProjectId, query.getProjectId())
                .like(StringUtils.hasText(query.getName()), BizIteration::getName, query.getName())
                .eq(StringUtils.hasText(query.getStatus()), BizIteration::getStatus, query.getStatus())
                .orderByDesc(BizIteration::getStartDate)
                .orderByDesc(BizIteration::getId);
        IPage<BizIteration> result = iterationMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    @Override
    public List<BizIteration> listByProject(Long projectId, String status) {
        return iterationMapper.selectList(new LambdaQueryWrapper<BizIteration>()
                .eq(projectId != null, BizIteration::getProjectId, projectId)
                .eq(StringUtils.hasText(status), BizIteration::getStatus, status)
                .orderByDesc(BizIteration::getStartDate)
                .orderByDesc(BizIteration::getId));
    }

    @Override
    public BizIteration detail(Long id) {
        return getIteration(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(IterationDto.IterationSaveReq req) {
        if (req.getProjectId() == null || refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException(ResultCode.PARAM_ERROR, "迭代名称不能为空");
        }
        checkDates(req);
        BizIteration iter = new BizIteration();
        iter.setProjectId(req.getProjectId());
        iter.setName(req.getName());
        iter.setDescription(req.getDescription());
        iter.setStartDate(req.getStartDate());
        iter.setEndDate(req.getEndDate());
        iter.setStatus("planning");
        iter.setPrevIterId(req.getPrevIterId());
        iter.setNextIterId(req.getNextIterId());
        iter.setDelFlag(0);
        iterationMapper.insert(iter);
        return iter.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, IterationDto.IterationSaveReq req) {
        BizIteration exist = getIteration(id);
        if ("ended".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "已结案的迭代不可编辑");
        }
        checkDates(req);
        BizIteration update = new BizIteration();
        update.setId(id);
        if (StringUtils.hasText(req.getName())) {
            update.setName(req.getName());
        }
        update.setDescription(req.getDescription());
        update.setStartDate(req.getStartDate());
        update.setEndDate(req.getEndDate());
        iterationMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        BizIteration iter = getIteration(id);
        if (!"planning".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅规划中的迭代可以删除，进行中请先撤销发布，已结案请保留记录");
        }
        // 解绑任务
        bindingMapper.delete(new LambdaQueryWrapper<BizTaskIterationBinding>()
                .eq(BizTaskIterationBinding::getIterationId, id));
        taskMapper.update(null, new LambdaUpdateWrapper<BizTask>()
                .eq(BizTask::getIterationId, id).set(BizTask::getIterationId, null));
        // 解除前后迭代引用
        iterationMapper.update(null, new LambdaUpdateWrapper<BizIteration>()
                .eq(BizIteration::getNextIterId, id).set(BizIteration::getNextIterId, null));
        iterationMapper.update(null, new LambdaUpdateWrapper<BizIteration>()
                .eq(BizIteration::getPrevIterId, id).set(BizIteration::getPrevIterId, null));
        iterationMapper.deleteById(id);
        progressRollupApi.refreshProject(iter.getProjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createNext(Long id, IterationDto.IterationSaveReq req) {
        BizIteration current = getIteration(id);
        req.setProjectId(current.getProjectId());
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException(ResultCode.PARAM_ERROR, "迭代名称不能为空");
        }
        req.setPrevIterId(id);
        req.setNextIterId(null);
        Long newId = create(req);
        BizIteration update = new BizIteration();
        update.setId(id);
        update.setNextIterId(newId);
        iterationMapper.updateById(update);
        return newId;
    }

    // ==================== 生命周期 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(Long id) {
        BizIteration iter = getIteration(id);
        if (!"planning".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅规划中的迭代可以发布");
        }
        long ongoing = iterationMapper.selectCount(new LambdaQueryWrapper<BizIteration>()
                .eq(BizIteration::getProjectId, iter.getProjectId())
                .eq(BizIteration::getStatus, "ongoing"));
        if (ongoing > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "项目已存在进行中的迭代，请先结案或撤销");
        }
        BizIteration update = new BizIteration();
        update.setId(id);
        update.setStatus("ongoing");
        update.setStartTime(LocalDateTime.now());
        iterationMapper.updateById(update);

        List<BizIterationTaskBaseline> baseline = snapshotBuilder.createBaseline(id, iter.getProjectId());
        Map<Long, BizIterationTaskBaseline> baselineMap = new HashMap<>();
        baseline.forEach(b -> baselineMap.put(b.getTaskId(), b));
        List<BizTask> tasks = snapshotBuilder.boundTasks(id);
        snapshotBuilder.writeProgressSnapshots(id, iter.getProjectId(), tasks, "START", baselineMap, null);
        return id;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void close(Long id) {
        BizIteration iter = getIteration(id);
        if (!"ongoing".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅进行中的迭代可以结案");
        }
        Map<Long, BizIterationTaskBaseline> baselineMap = snapshotBuilder.baselineMap(id);
        List<BizTask> tasks = snapshotBuilder.boundTasks(id);
        snapshotBuilder.createCloseSnapshot(id);
        Map<String, BizIterationProgressSnapshot> startMap = snapshotBuilder.snapshotMap(id, "START");
        snapshotBuilder.writeProgressSnapshots(id, iter.getProjectId(), tasks, "END", baselineMap, startMap);

        BizIteration update = new BizIteration();
        update.setId(id);
        update.setStatus("ended");
        update.setEndTime(LocalDateTime.now());
        update.setClosedBy(LoginHelper.getUsername());
        update.setClosedAt(LocalDateTime.now());
        iterationMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long id) {
        BizIteration iter = getIteration(id);
        if (!"ongoing".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅进行中的迭代可以撤销发布");
        }
        snapshotBuilder.deleteBaselineAndProgress(id);
        snapshotBuilder.deleteSnapshots(id);
        BizIteration update = new BizIteration();
        update.setId(id);
        update.setStatus("planning");
        update.setStartTime(null);
        iterationMapper.updateById(update);
    }

    // ==================== 任务绑定 ====================

    @Override
    public List<BizTask> tasks(Long iterationId, String scope) {
        getIteration(iterationId);
        List<BizTask> tasks = snapshotBuilder.boundTasks(iterationId);
        if ("todo".equalsIgnoreCase(scope)) {
            tasks = tasks.stream().filter(t -> !"DONE".equals(t.getStatus())).toList();
        }
        Map<Long, BizTaskIterationBinding> bindings = snapshotBuilder.bindings(iterationId);
        Map<Long, String> names = userNames(tasks.stream().map(BizTask::getAssigneeId).toList());
        for (BizTask t : tasks) {
            BizTaskIterationBinding b = bindings.get(t.getId());
            t.setPlannedProgress(b != null ? b.getPlannedProgress() : BigDecimal.ZERO);
            t.setAssigneeName(names.get(t.getAssigneeId()));
        }
        return tasks;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bind(IterationDto.BindingReq req) {
        BizIteration iter = getIteration(req.getIterationId());
        if ("ended".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "已结案的迭代不能绑定任务");
        }
        BizTask task = taskMapper.selectById(req.getTaskId());
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(task.getProjectId(), iter.getProjectId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "任务不属于该迭代所在项目");
        }
        if (task.getIterationId() != null && !Objects.equals(task.getIterationId(), iter.getId())) {
            BizIteration old = iterationMapper.selectById(task.getIterationId());
            if (old != null && "ended".equals(old.getStatus())) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "任务所属迭代已结案，不可移动到其他迭代");
            }
        }
        BigDecimal planned = req.getPlannedProgress() == null ? BigDecimal.ZERO : req.getPlannedProgress();
        checkPercent(planned, "计划进度");
        bindTask(task, iter.getId(), planned);
        progressRollupApi.refreshProject(iter.getProjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbind(Long taskId) {
        BizTask task = taskMapper.selectById(taskId);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        if (task.getIterationId() == null) {
            return;
        }
        checkTaskEditable(task);
        detachTask(task);
        progressRollupApi.refreshProject(task.getProjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTask(Long iterationId, Long taskId) {
        BizTask task = taskMapper.selectById(taskId);
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(task.getIterationId(), iterationId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "任务不在该迭代中");
        }
        checkTaskEditable(task);
        detachTask(task);
        progressRollupApi.refreshProject(task.getProjectId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addFromIteration(Long targetIterationId, IterationDto.SourceTaskReq req) {
        BizIteration target = getIteration(targetIterationId);
        if ("ended".equals(target.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "目标迭代已结案，不能带入任务");
        }
        BizIteration source = getIteration(req.getSourceIterationId());
        if (!Objects.equals(source.getProjectId(), target.getProjectId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "来源迭代与目标迭代不属于同一项目");
        }
        List<BizTask> sourceTasks = snapshotBuilder.boundTasks(source.getId());
        if (req.getTaskIds() != null && !req.getTaskIds().isEmpty()) {
            Set<Long> wanted = req.getTaskIds().stream().filter(Objects::nonNull).collect(Collectors.toSet());
            sourceTasks = sourceTasks.stream().filter(t -> wanted.contains(t.getId())).toList();
        }
        int count = 0;
        for (BizTask t : sourceTasks) {
            if (Objects.equals(t.getIterationId(), target.getId())) {
                continue;
            }
            bindTask(t, target.getId(), BigDecimal.ZERO);
            count++;
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int carryOver(IterationDto.CarryOverReq req) {
        BizIteration from = getIteration(req.getFromIterationId());
        BizIteration to = getIteration(req.getToIterationId());
        if (!Objects.equals(from.getProjectId(), to.getProjectId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "来源迭代与目标迭代不属于同一项目");
        }
        if ("ended".equals(to.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "目标迭代已结案，不能结转任务");
        }
        List<BizTask> unfinished = snapshotBuilder.boundTasks(from.getId()).stream()
                .filter(t -> !"DONE".equals(t.getStatus()))
                .filter(t -> !Objects.equals(t.getIterationId(), to.getId()))
                .toList();
        int count = 0;
        for (BizTask t : unfinished) {
            BigDecimal remaining = HUNDRED.subtract(t.getProgress() == null ? BigDecimal.ZERO : t.getProgress());
            if (remaining.compareTo(BigDecimal.ZERO) < 0) {
                remaining = BigDecimal.ZERO;
            }
            bindTask(t, to.getId(), remaining.setScale(2, RoundingMode.HALF_UP));
            count++;
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProgress(Long iterationId, IterationDto.ProgressUpdateReq req) {
        BizIteration iter = getIteration(iterationId);
        if ("ended".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "已结案的迭代不可调整计划进度");
        }
        if (req.getItems() == null || req.getItems().isEmpty()) {
            return;
        }
        Map<Long, BizTaskIterationBinding> bindings = snapshotBuilder.bindings(iterationId);
        for (IterationDto.TaskProgressItem item : req.getItems()) {
            if (item.getTaskId() == null || item.getProgress() == null) {
                continue;
            }
            checkPercent(item.getProgress(), "计划进度");
            BizTaskIterationBinding binding = bindings.get(item.getTaskId());
            if (binding == null) {
                throw new BizException(ResultCode.DATA_NOT_EXIST, "任务未绑定当前迭代: " + item.getTaskId());
            }
            BizTaskIterationBinding update = new BizTaskIterationBinding();
            update.setId(binding.getId());
            update.setPlannedProgress(item.getProgress());
            bindingMapper.updateById(update);
        }
    }

    // ==================== 指标 / 报告 ====================

    @Override
    public IterationDto.IterationMetrics current(Long id) {
        IterationDto.IterationMetrics m = metrics(id);
        BizIteration iter = getIteration(id);
        m.setCurrentProgress(m.getWeightedProgress());
        BigDecimal predicted = null;
        if (iter.getStartDate() != null && iter.getEndDate() != null) {
            long totalDays = ChronoUnit.DAYS.between(iter.getStartDate(), iter.getEndDate()) + 1;
            long elapsed = ChronoUnit.DAYS.between(iter.getStartDate(), LocalDate.now()) + 1;
            BigDecimal current = m.getCurrentProgress() == null ? BigDecimal.ZERO : m.getCurrentProgress();
            if (elapsed <= 0) {
                predicted = BigDecimal.ZERO;
            } else if (elapsed >= totalDays || totalDays <= 0) {
                predicted = current;
            } else {
                predicted = current.multiply(new BigDecimal(totalDays))
                        .divide(new BigDecimal(elapsed), 2, RoundingMode.HALF_UP);
                if (predicted.compareTo(HUNDRED) > 0) {
                    predicted = HUNDRED;
                }
            }
        }
        m.setPredictedProgress(predicted);
        return m;
    }

    @Override
    public IterationDto.IterationMetrics predicted(Long id) {
        IterationDto.IterationMetrics m = current(id);
        m.setPredictedProgress(m.getPredictedProgress() == null ? m.getCurrentProgress() : m.getPredictedProgress());
        return m;
    }

    @Override
    public IterationDto.IterationMetrics metrics(Long id) {
        BizIteration iter = getIteration(id);
        List<BizTask> tasks = snapshotBuilder.boundTasks(id);
        Map<Long, BizIterationTaskBaseline> baseline = snapshotBuilder.baselineMap(id);
        Map<Long, BizTaskIterationBinding> bindings = snapshotBuilder.bindings(id);
        boolean ended = "ended".equals(iter.getStatus());

        IterationDto.IterationMetrics m = new IterationDto.IterationMetrics();
        m.setIterationId(id);
        m.setName(iter.getName());
        m.setStatus(iter.getStatus());
        m.setProjectId(iter.getProjectId());
        m.setStartDate(iter.getStartDate());
        m.setEndDate(iter.getEndDate());
        m.setTaskScope("ALL");
        int total = tasks.size();
        int completed = WeightCalculator.completedCount(tasks);
        m.setTotalTasks(total);
        m.setCompletedTasks(completed);
        m.setRemainingTasks(total - completed);
        BigDecimal countProgress = total == 0 ? BigDecimal.ZERO
                : new BigDecimal(completed).multiply(HUNDRED).divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);
        m.setCountProgress(countProgress);
        m.setCompletionRate(countProgress);

        BigDecimal weighted = calculator.weightedProgress(tasks);
        m.setWeightedProgress(weighted);
        m.setActualProgress(weighted);

        BigDecimal planned = calculator.weightedProgress(tasks, t -> {
            BizIterationTaskBaseline b = baseline.get(t.getId());
            if (b != null) {
                return nvl(b.getPlannedProgress());
            }
            if (ended) {
                return HUNDRED;
            }
            BizTaskIterationBinding bd = bindings.get(t.getId());
            return bd == null ? BigDecimal.ZERO : nvl(bd.getPlannedProgress());
        });
        m.setPlannedProgress(planned);
        m.setDeviation(weighted.subtract(planned).setScale(2, RoundingMode.HALF_UP));

        if (!baseline.isEmpty()) {
            List<BizTask> baselineTasks = tasks.stream().filter(t -> baseline.containsKey(t.getId())).toList();
            BigDecimal baselineProgress = calculator.weightedProgress(baselineTasks,
                    t -> nvl(baseline.get(t.getId()).getProgress()));
            m.setBaselineProgress(baselineProgress);
        }
        return m;
    }

    @Override
    public List<IterationDto.IterationMetrics> reportList(Long projectId) {
        List<BizIteration> list = iterationMapper.selectList(new LambdaQueryWrapper<BizIteration>()
                .eq(projectId != null, BizIteration::getProjectId, projectId)
                .eq(BizIteration::getStatus, "ended")
                .orderByDesc(BizIteration::getEndDate)
                .orderByDesc(BizIteration::getId));
        List<IterationDto.IterationMetrics> result = new ArrayList<>();
        for (BizIteration iter : list) {
            result.add(metrics(iter.getId()));
        }
        return result;
    }

    @Override
    public IterationDto.ReportDetail reportDetail(Long id) {
        getIteration(id);
        IterationDto.ReportDetail detail = new IterationDto.ReportDetail();
        detail.setMetrics(metrics(id));
        List<BizIterationProgressSnapshot> dims = snapshots(id, "END", null);
        if (dims.isEmpty()) {
            dims = snapshots(id, "START", null);
        }
        detail.setDimensions(dims);
        detail.setBaselineTasks(baseline(id));
        detail.setCloseTasks(closeSnapshot(id));
        return detail;
    }

    @Override
    public List<BizIterationProgressSnapshot> snapshots(Long id, String snapshotType, String dimensionType) {
        return progressSnapshotMapper.selectList(new LambdaQueryWrapper<BizIterationProgressSnapshot>()
                .eq(BizIterationProgressSnapshot::getIterationId, id)
                .eq(StringUtils.hasText(snapshotType), BizIterationProgressSnapshot::getSnapshotType, snapshotType)
                .eq(StringUtils.hasText(dimensionType), BizIterationProgressSnapshot::getDimensionType, dimensionType)
                .orderByAsc(BizIterationProgressSnapshot::getId));
    }

    @Override
    public List<BizIterationTaskBaseline> baseline(Long id) {
        return baselineMapper.selectList(new LambdaQueryWrapper<BizIterationTaskBaseline>()
                .eq(BizIterationTaskBaseline::getIterationId, id).orderByAsc(BizIterationTaskBaseline::getId));
    }

    @Override
    public List<BizIterationTaskCloseSnapshot> closeSnapshot(Long id) {
        return closeMapper.selectList(new LambdaQueryWrapper<BizIterationTaskCloseSnapshot>()
                .eq(BizIterationTaskCloseSnapshot::getIterationId, id).orderByAsc(BizIterationTaskCloseSnapshot::getId));
    }

    @Override
    public byte[] exportReport(Long id) {
        BizIteration iter = getIteration(id);
        IterationDto.ReportDetail detail = reportDetail(id);
        IterationDto.IterationMetrics m = detail.getMetrics();
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // 概览
            Sheet s1 = wb.createSheet("迭代概览");
            String[][] overview = {
                    {"迭代名称", nvlStr(iter.getName())},
                    {"所属项目", String.valueOf(iter.getProjectId())},
                    {"迭代状态", nvlStr(iter.getStatus())},
                    {"开始日期", iter.getStartDate() == null ? "" : iter.getStartDate().toString()},
                    {"结束日期", iter.getEndDate() == null ? "" : iter.getEndDate().toString()},
                    {"任务总数", String.valueOf(m.getTotalTasks())},
                    {"已完成任务", String.valueOf(m.getCompletedTasks())},
                    {"任务数进度(%)", nvlStr(m.getCountProgress())},
                    {"加权进度(%)", nvlStr(m.getWeightedProgress())},
                    {"计划进度(%)", nvlStr(m.getPlannedProgress())},
                    {"进度偏差(%)", nvlStr(m.getDeviation())},
                    {"基线进度(%)", nvlStr(m.getBaselineProgress())},
                    {"结案时间", iter.getClosedAt() == null ? "" : iter.getClosedAt().toString()},
                    {"结案人", nvlStr(iter.getClosedBy())}
            };
            for (int i = 0; i < overview.length; i++) {
                Row r = s1.createRow(i);
                Cell c0 = r.createCell(0);
                c0.setCellValue(overview[i][0]);
                c0.setCellStyle(headerStyle);
                r.createCell(1).setCellValue(overview[i][1]);
            }
            s1.setColumnWidth(0, 20 * 256);
            s1.setColumnWidth(1, 40 * 256);

            // 维度对比
            Sheet s2 = wb.createSheet("维度对比");
            String[] dimHeaders = {"维度", "维度值", "父维度", "任务数", "完成数", "计划进度(%)", "实际进度(%)", "起始进度(%)", "进度偏差(%)"};
            Row dh = s2.createRow(0);
            for (int i = 0; i < dimHeaders.length; i++) {
                Cell c = dh.createCell(i);
                c.setCellValue(dimHeaders[i]);
                c.setCellStyle(headerStyle);
            }
            int rowIdx = 1;
            for (BizIterationProgressSnapshot s : detail.getDimensions()) {
                Row r = s2.createRow(rowIdx++);
                r.createCell(0).setCellValue(nvlStr(s.getDimensionType()));
                r.createCell(1).setCellValue(nvlStr(s.getDimensionValue()));
                r.createCell(2).setCellValue(nvlStr(s.getParentDimension()));
                r.createCell(3).setCellValue(s.getTaskCount() == null ? 0 : s.getTaskCount());
                r.createCell(4).setCellValue(s.getCompletedCount() == null ? 0 : s.getCompletedCount());
                r.createCell(5).setCellValue(nvlStr(s.getPlannedProgress()));
                r.createCell(6).setCellValue(nvlStr(s.getActualProgress()));
                r.createCell(7).setCellValue(nvlStr(s.getStartProgress()));
                BigDecimal deviation = nvl(s.getActualProgress()).subtract(nvl(s.getPlannedProgress()));
                r.createCell(8).setCellValue(deviation.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            for (int i = 0; i < dimHeaders.length; i++) {
                s2.setColumnWidth(i, 18 * 256);
            }

            // 任务清单
            Sheet s3 = wb.createSheet("任务清单");
            String[] taskHeaders = {"任务ID", "任务标题", "优先级", "状态", "进度(%)", "预估工时", "实际工时", "权重"};
            Row th = s3.createRow(0);
            for (int i = 0; i < taskHeaders.length; i++) {
                Cell c = th.createCell(i);
                c.setCellValue(taskHeaders[i]);
                c.setCellStyle(headerStyle);
            }
            int tIdx = 1;
            Map<Long, BizIterationTaskCloseSnapshot> closeMap = detail.getCloseTasks().stream()
                    .collect(Collectors.toMap(BizIterationTaskCloseSnapshot::getTaskId, s -> s, (a, b) -> a));
            List<BizIterationTaskBaseline> rows = detail.getBaselineTasks();
            for (BizIterationTaskBaseline b : rows) {
                Row r = s3.createRow(tIdx++);
                r.createCell(0).setCellValue(b.getTaskId() == null ? 0 : b.getTaskId());
                r.createCell(1).setCellValue(nvlStr(b.getTitle()));
                r.createCell(2).setCellValue(nvlStr(b.getPriority()));
                BizIterationTaskCloseSnapshot cs = closeMap.get(b.getTaskId());
                r.createCell(3).setCellValue(nvlStr(cs != null ? cs.getStatus() : b.getStatus()));
                r.createCell(4).setCellValue(nvlStr(cs != null ? cs.getProgress() : b.getProgress()));
                r.createCell(5).setCellValue(nvlStr(b.getEstimatedHours()));
                r.createCell(6).setCellValue(nvlStr(cs != null ? cs.getActualHours() : b.getActualHours()));
                r.createCell(7).setCellValue(nvlStr(b.getWeight()));
            }
            for (int i = 0; i < taskHeaders.length; i++) {
                s3.setColumnWidth(i, 18 * 256);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException(ResultCode.SERVER_ERROR, "导出迭代报告失败：" + e.getMessage());
        }
    }

    // ==================== 私有工具 ====================

    private BizIteration getIteration(Long id) {
        BizIteration iter = iterationMapper.selectById(id);
        BizException.notNull(iter, ResultCode.DATA_NOT_EXIST);
        return iter;
    }

    private void checkDates(IterationDto.IterationSaveReq req) {
        if (req.getStartDate() != null && req.getEndDate() != null && req.getStartDate().isAfter(req.getEndDate())) {
            throw new BizException(ResultCode.PARAM_ERROR, "结束日期不能早于开始日期");
        }
    }

    private void checkPercent(BigDecimal v, String label) {
        if (v == null || v.compareTo(BigDecimal.ZERO) < 0 || v.compareTo(HUNDRED) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR, label + "必须在 0~100 之间");
        }
    }

    private void checkTaskEditable(BizTask task) {
        if (task.getIterationId() == null) {
            return;
        }
        BizIteration iter = iterationMapper.selectById(task.getIterationId());
        if (iter != null && "ended".equals(iter.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "任务所在迭代已结案，不可调整");
        }
    }

    private void bindTask(BizTask task, Long iterationId, BigDecimal plannedProgress) {
        BizTaskIterationBinding exist = bindingMapper.selectOne(new LambdaQueryWrapper<BizTaskIterationBinding>()
                .eq(BizTaskIterationBinding::getTaskId, task.getId()).last("LIMIT 1"));
        if (exist != null) {
            BizTaskIterationBinding update = new BizTaskIterationBinding();
            update.setId(exist.getId());
            update.setIterationId(iterationId);
            update.setPlannedProgress(plannedProgress);
            bindingMapper.updateById(update);
        } else {
            BizTaskIterationBinding binding = new BizTaskIterationBinding();
            binding.setTaskId(task.getId());
            binding.setIterationId(iterationId);
            binding.setPlannedProgress(plannedProgress);
            binding.setDelFlag(0);
            bindingMapper.insert(binding);
        }
        taskMapper.update(null, new LambdaUpdateWrapper<BizTask>()
                .eq(BizTask::getId, task.getId())
                .set(BizTask::getIterationId, iterationId));
        task.setIterationId(iterationId);
    }

    private void detachTask(BizTask task) {
        bindingMapper.delete(new LambdaQueryWrapper<BizTaskIterationBinding>()
                .eq(BizTaskIterationBinding::getTaskId, task.getId()));
        taskMapper.update(null, new LambdaUpdateWrapper<BizTask>()
                .eq(BizTask::getId, task.getId())
                .set(BizTask::getIterationId, null));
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

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String nvlStr(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof BigDecimal d) {
            return d.stripTrailingZeros().toPlainString();
        }
        return v.toString();
    }
}