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
 * 里程碑。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_milestone")
public class BizMilestone extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private String name;

    private String description;

    private LocalDate plannedDate;

    private LocalDate actualDate;

    private String status;

    private BigDecimal weight;

    private BigDecimal progress;

    private Integer totalTasks;

    private Integer completedTasks;

    private BigDecimal totalHours;

    private BigDecimal completedHours;

    private Integer sortOrder;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}