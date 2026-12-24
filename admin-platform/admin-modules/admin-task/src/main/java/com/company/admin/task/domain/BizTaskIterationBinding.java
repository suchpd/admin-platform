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
 * 任务-迭代绑定（携带计划进度）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_task_iteration_binding")
public class BizTaskIterationBinding extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;

    private Long iterationId;

    private BigDecimal plannedProgress;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}