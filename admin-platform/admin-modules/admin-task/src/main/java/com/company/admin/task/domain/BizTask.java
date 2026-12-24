package com.company.admin.task.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 任务。状态：TODO / IN_PROGRESS / TESTING / DONE；优先级：URGENT / HIGH / MEDIUM / LOW。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_task")
public class BizTask extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long iterationId;

    private Long milestoneId;

    private Long moduleId;

    private String phase;

    private Long parentId;

    private String title;

    private String description;

    private Long assigneeId;

    private Long teamId;

    private String priority;

    private String status;

    private BigDecimal weight;

    private BigDecimal progress;

    private BigDecimal estimatedHours;

    private BigDecimal actualHours;

    private LocalDate startDate;

    private LocalDate dueDate;

    private LocalDateTime completedAt;

    private LocalDateTime progressUpdatedAt;

    private Integer version;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    // ===== 展示字段（非表字段） =====
    @TableField(exist = false)
    private String assigneeName;
    @TableField(exist = false)
    private String projectName;
    @TableField(exist = false)
    private String iterationName;
    @TableField(exist = false)
    private String moduleName;
    @TableField(exist = false)
    private String teamName;
    @TableField(exist = false)
    private String parentTitle;
    @TableField(exist = false)
    private BigDecimal plannedProgress;
}