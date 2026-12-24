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
 * 迭代进度快照（START / END × 全维度）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_iteration_progress_snapshot")
public class BizIterationProgressSnapshot extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long iterationId;

    /** START / END */
    private String snapshotType;

    /** PROJECT / PHASE / LEVEL1 / LEVEL2 / LEVEL3 / LEAF / TASK */
    private String dimensionType;

    private String dimensionValue;

    private String parentDimension;

    private BigDecimal startProgress;

    private BigDecimal endProgress;

    private BigDecimal plannedProgress;

    private BigDecimal actualProgress;

    private Integer taskCount;

    private Integer completedCount;

    private BigDecimal estimatedHours;

    private BigDecimal actualHours;

    private BigDecimal countProgress;

    private Long taskId;

    private BigDecimal baselineProgress;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}