package com.company.admin.task.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 迭代任务基线快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_iteration_task_baseline")
public class BizIterationTaskBaseline extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long iterationId;

    private Long taskId;

    private String title;

    private String status;

    private String priority;

    private BigDecimal progress;

    private BigDecimal estimatedHours;

    private BigDecimal actualHours;

    private BigDecimal weight;

    private BigDecimal plannedProgress;

    private Long assigneeId;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}