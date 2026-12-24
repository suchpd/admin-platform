package com.company.admin.task.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskComment;
import com.company.admin.task.domain.BizTaskLog;
import com.company.admin.task.domain.BizTaskProgressLog;
import com.company.admin.task.dto.TaskDto;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 任务服务。
 */
public interface TaskService {

    PageResult<BizTask> page(TaskDto.TaskQuery query);

    BizTask detail(Long id);

    Long create(TaskDto.TaskSaveReq req);

    void update(Long id, TaskDto.TaskSaveReq req);

    void delete(Long id);

    void batch(TaskDto.TaskBatchReq req);

    void changeStatus(Long id, String status);

    void changeProgress(Long id, BigDecimal progress, String remark);

    void assign(Long id, Long assigneeId);

    void addComment(Long taskId, String content);

    List<BizTaskComment> comments(Long taskId);

    void deleteComment(Long commentId);

    List<BizTaskLog> logs(Long taskId);

    List<BizTaskProgressLog> progressLogs(Long taskId);

    List<TaskDto.GanttRow> gantt(Long projectId);

    Map<String, Object> stats(String dimension, Long projectId, Long iterationId, Long teamId);

    List<BizTask> myPending(int limit);

    List<BizTask> listByIteration(Long iterationId);

    Map<String, Object> importExcel(MultipartFile file, Long projectId);
}