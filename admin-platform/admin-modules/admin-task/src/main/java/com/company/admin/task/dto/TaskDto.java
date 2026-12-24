package com.company.admin.task.dto;

import com.company.admin.common.core.PageQuery;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 任务相关 DTO。
 */
public class TaskDto {

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class TaskQuery extends PageQuery {
        private Long projectId;
        private Long iterationId;
        private Long milestoneId;
        private Long moduleId;
        private String status;
        private String priority;
        private Long assigneeId;
        private Long teamId;
        private String keyword;
        private Boolean unassigned;
        private Boolean notDone;
        private LocalDate startDateFrom;
        private LocalDate startDateTo;
        private LocalDate dueDateFrom;
        private LocalDate dueDateTo;
    }

    @Data
    public static class TaskSaveReq {
        @NotNull(message = "项目不能为空")
        private Long projectId;
        private Long iterationId;
        private Long milestoneId;
        private Long moduleId;
        private String phase;
        private Long parentId;
        @NotBlank(message = "任务标题不能为空")
        private String title;
        private String description;
        private Long assigneeId;
        private Long teamId;
        private String priority;
        private String status;
        private BigDecimal estimatedHours;
        private BigDecimal actualHours;
        private LocalDate startDate;
        private LocalDate dueDate;
        private BigDecimal progress;
    }

    @Data
    public static class TaskStatusReq {
        @NotBlank(message = "状态不能为空")
        private String status;
    }

    @Data
    public static class TaskProgressReq {
        @NotNull(message = "进度不能为空")
        private BigDecimal progress;
        private String remark;
    }

    @Data
    public static class TaskAssignReq {
        private Long assigneeId;
    }

    @Data
    public static class TaskBatchReq {
        private List<Long> ids;
        /** status / priority / assignee / iteration / delete */
        @NotBlank(message = "操作类型不能为空")
        private String action;
        private String value;
        private Long longValue;
        private BigDecimal decimalValue;
    }

    @Data
    public static class CommentReq {
        @NotBlank(message = "评论内容不能为空")
        private String content;
    }

    /** 甘特图返回行 */
    @Data
    public static class GanttRow {
        private Long id;
        private String title;
        private Long parentId;
        private String status;
        private String priority;
        private BigDecimal progress;
        private LocalDate startDate;
        private LocalDate dueDate;
        private String assigneeName;
        private String iterationName;
        private String moduleName;
        private List<GanttRow> children;
        private List<Long> dependencies;
    }
}