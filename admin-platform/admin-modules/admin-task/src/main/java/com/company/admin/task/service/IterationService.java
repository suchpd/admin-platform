package com.company.admin.task.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.task.domain.BizIteration;
import com.company.admin.task.domain.BizIterationProgressSnapshot;
import com.company.admin.task.domain.BizIterationTaskBaseline;
import com.company.admin.task.domain.BizIterationTaskCloseSnapshot;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.dto.IterationDto;

import java.util.List;

/**
 * 迭代服务。
 */
public interface IterationService {

    PageResult<BizIteration> page(IterationDto.IterationQuery query);

    List<BizIteration> listByProject(Long projectId, String status);

    BizIteration detail(Long id);

    Long create(IterationDto.IterationSaveReq req);

    void update(Long id, IterationDto.IterationSaveReq req);

    void delete(Long id);

    Long createNext(Long id, IterationDto.IterationSaveReq req);

    /** 发布：planning → ongoing，生成基线 + START 快照 */
    Long publish(Long id);

    /** 结案：ongoing → ended，生成结案快照 + END 快照 */
    void close(Long id);

    /** 撤销发布：ongoing → planning，清理基线/快照 */
    void revoke(Long id);

    /** 迭代任务列表（scope: all / todo 未完成） */
    List<BizTask> tasks(Long iterationId, String scope);

    void bind(IterationDto.BindingReq req);

    void unbind(Long taskId);

    void removeTask(Long iterationId, Long taskId);

    /** 从来源迭代带入任务（sourceIterationId + 可选 taskIds） */
    int addFromIteration(Long targetIterationId, IterationDto.SourceTaskReq req);

    /** 未完成任务结转到下一迭代 */
    int carryOver(IterationDto.CarryOverReq req);

    /** 批量更新任务计划进度 */
    void updateProgress(Long iterationId, IterationDto.ProgressUpdateReq req);

    IterationDto.IterationMetrics current(Long id);

    IterationDto.IterationMetrics predicted(Long id);

    IterationDto.IterationMetrics metrics(Long id);

    List<IterationDto.IterationMetrics> reportList(Long projectId);

    IterationDto.ReportDetail reportDetail(Long id);

    List<BizIterationProgressSnapshot> snapshots(Long id, String snapshotType, String dimensionType);

    List<BizIterationTaskBaseline> baseline(Long id);

    List<BizIterationTaskCloseSnapshot> closeSnapshot(Long id);

    byte[] exportReport(Long id);
}