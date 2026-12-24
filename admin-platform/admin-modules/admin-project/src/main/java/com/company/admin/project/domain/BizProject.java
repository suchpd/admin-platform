package com.company.admin.project.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 项目。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_project")
public class BizProject extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String code;

    private String description;

    private LocalDate startDate;

    private LocalDate endDate;

    /** PLANNING / ACTIVE / COMPLETED / PAUSED */
    private String status;

    private Long managerId;

    private BigDecimal progress;

    private Integer totalTasks;

    private Integer completedTasks;

    private BigDecimal totalHours;

    private BigDecimal completedHours;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}