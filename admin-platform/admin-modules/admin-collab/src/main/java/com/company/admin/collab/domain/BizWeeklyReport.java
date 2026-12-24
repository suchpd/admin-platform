package com.company.admin.collab.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 周报。status：DRAFT / SUBMITTED / APPROVED / REJECTED。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_weekly_report")
public class BizWeeklyReport extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long userId;

    private LocalDate weekStart;

    private LocalDate weekEnd;

    private String content;

    private String planContent;

    private String riskContent;

    private String status;

    private String approvedBy;

    private LocalDateTime approvedAt;

    private String approveComment;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private String userName;

    @TableField(exist = false)
    private String projectName;
}