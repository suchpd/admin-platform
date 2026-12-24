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
 * 迭代相关 DTO。
 */
public class IterationDto {

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class IterationQuery extends PageQuery {
        private Long projectId;
        private String name;
        private String status;
    }

    @Data
    public static class IterationSaveReq {
        @NotNull(message = "项目不能为空")
        private Long projectId;
        @NotBlank(message = "迭代名称不能为空")
        private String name;
        private String description;
        private LocalDate startDate;
        private LocalDate endDate;
        private Long prevIterId;
        private Long nextIterId;
    }

    @Data
    public static class BindingReq {
        @NotNull(message = "任务不能为空")
        private Long taskId;
        @NotNull(message = "迭代不能为空")
        private Long iterationId;
        private BigDecimal plannedProgress;
    }

    @Data
    public static class SortReq {
        private List<Long> taskIds;
    }

    @Data
    public static class CloseReq {
        private String remark;
    }

    @Data
    public static class SourceTaskReq {
        @NotNull(message = "源迭代不能为空")
        private Long sourceIterationId;
        private List<Long> taskIds;
    }

    @Data
    public static class CarryOverReq {
        @NotNull(message = "源迭代不能为空")
        private Long fromIterationId;
        @NotNull(message = "目标迭代不能为空")
        private Long toIterationId;
    }

    @Data
    public static class ProgressUpdateReq {
        private List<TaskProgressItem> items;
    }

    @Data
    public static class TaskProgressItem {
        private Long taskId;
        private BigDecimal progress;
    }

    /** 迭代指标（当前 / 结案 通用） */
    @Data
    public static class IterationMetrics {
        private Long iterationId;
        private String taskScope;
        private Integer totalTasks;
        private Integer completedTasks;
        private Integer remainingTasks;
        private BigDecimal countProgress;
        private BigDecimal weightedProgress;
        private BigDecimal plannedProgress;
        private BigDecimal deviation;
        private BigDecimal baselineProgress;
        private BigDecimal actualProgress;
        private BigDecimal currentProgress;
        private BigDecimal predictedProgress;
        private BigDecimal completionRate;
        private Integer addedTasks;
        private Integer removedTasks;
        private Integer changedTasks;
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;
        private String name;
        private Long projectId;
    }

    /** 迭代报告详情 */
    @Data
    public static class ReportDetail {
        private IterationMetrics metrics;
        private List<com.company.admin.task.domain.BizIterationProgressSnapshot> dimensions;
        private List<com.company.admin.task.domain.BizIterationTaskBaseline> baselineTasks;
        private List<com.company.admin.task.domain.BizIterationTaskCloseSnapshot> closeTasks;
    }
}