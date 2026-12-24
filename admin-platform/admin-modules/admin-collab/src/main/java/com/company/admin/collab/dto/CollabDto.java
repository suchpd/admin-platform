package com.company.admin.collab.dto;

import com.company.admin.common.core.PageQuery;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 协同域 DTO（反馈/文档/周报/纪要/知识库/通知）。
 */
public class CollabDto {

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class FeedbackQuery extends PageQuery {
        private String keyword;
        private String feedbackType;
        private String trackStatus;
        private Long projectId;
        private String appName;
    }

    @Data
    public static class FeedbackSaveReq {
        private Long projectId;
        private String appName;
        private String menuName;
        @NotBlank(message = "反馈内容不能为空")
        private String content;
        private String feedbackType;
        private String reporter;
        private String reportUnit;
        private LocalDateTime reportTime;
        private String handleStatus;
        private String trackStatus;
    }

    @Data
    public static class TrackStatusReq {
        @NotBlank(message = "跟踪状态不能为空")
        private String trackStatus;
        private String handleStatus;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class DocumentQuery extends PageQuery {
        private Long projectId;
        private String name;
        private String category;
        private Integer status;
        private String reviewStatus;
    }

    @Data
    public static class DocumentSaveReq {
        @NotBlank(message = "文档名称不能为空")
        private String name;
        private String description;
        @NotNull(message = "项目不能为空")
        private Long projectId;
        private String category;
        private String securityLevel;
    }

    @Data
    public static class ReviewReq {
        @NotBlank(message = "审核结果不能为空")
        private String reviewStatus;
        private String reviewComment;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class WeeklyQuery extends PageQuery {
        private Long projectId;
        private Long userId;
        private String status;
        private LocalDate weekStartFrom;
        private LocalDate weekStartTo;
    }

    @Data
    public static class WeeklySaveReq {
        @NotNull(message = "项目不能为空")
        private Long projectId;
        @NotNull(message = "周开始日期不能为空")
        private LocalDate weekStart;
        @NotNull(message = "周结束日期不能为空")
        private LocalDate weekEnd;
        private String content;
        private String planContent;
        private String riskContent;
    }

    @Data
    public static class ApproveReq {
        @NotBlank(message = "审批结果不能为空")
        private String status;
        private String comment;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class MinutesQuery extends PageQuery {
        private Long projectId;
        private String keyword;
        private LocalDate dateFrom;
        private LocalDate dateTo;
    }

    @Data
    public static class MinutesSaveReq {
        private Long projectId;
        @NotBlank(message = "标题不能为空")
        private String title;
        private LocalDateTime meetingTime;
        private String location;
        private String attendees;
        private String content;
        private String decisions;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class KnowledgeQuery extends PageQuery {
        private Long categoryId;
        private String keyword;
        private Integer status;
    }

    @Data
    public static class CategorySaveReq {
        @NotBlank(message = "分类名称不能为空")
        private String name;
        private Integer sortOrder;
    }

    @Data
    public static class ArticleSaveReq {
        private Long categoryId;
        @NotBlank(message = "标题不能为空")
        private String title;
        private String content;
        private Integer status;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class NotificationQuery extends PageQuery {
        private Integer isRead;
        private String type;
    }
}