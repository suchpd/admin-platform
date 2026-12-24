package com.company.admin.project.dto;

import com.company.admin.common.core.PageQuery;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目域 DTO。
 */
public class ProjectDto {

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class ProjectQuery extends PageQuery {
        private String name;
        private String code;
        private String status;
        private Long managerId;
    }

    @Data
    public static class ProjectSaveReq {
        @NotBlank(message = "项目名称不能为空")
        private String name;
        @NotBlank(message = "项目编码不能为空")
        private String code;
        private String description;
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;
        private Long managerId;
    }

    @Data
    public static class ProjectResp {
        private Long id;
        private String name;
        private String code;
        private String description;
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;
        private Long managerId;
        private String managerName;
        private BigDecimal progress;
        private Integer totalTasks;
        private Integer completedTasks;
        private BigDecimal totalHours;
        private BigDecimal completedHours;
        private LocalDateTime createTime;
    }

    @Data
    public static class MemberAddReq {
        private List<Long> userIds;
        private String role;
    }

    @Data
    public static class MemberRoleReq {
        private String role;
    }

    @Data
    public static class MemberResp {
        private Long id;
        private Long projectId;
        private Long userId;
        private String username;
        private String nickname;
        private String role;
        private LocalDateTime joinedAt;
    }

    @Data
    public static class MilestoneSaveReq {
        private Long projectId;
        private String name;
        private String description;
        private LocalDate plannedDate;
        private LocalDate actualDate;
        private String status;
        private BigDecimal weight;
        private Integer sortOrder;
    }

    @Data
    public static class ModuleSaveReq {
        private Long projectId;
        private Long parentId;
        private String name;
        private String phase;
        private String description;
        private Integer sortOrder;
    }

    @Data
    public static class ModuleMoveReq {
        private Long newParentId;
        private Integer sortOrder;
    }
}