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

/**
 * 任务进度日志。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_task_progress_log")
public class BizTaskProgressLog extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;

    private Long userId;

    private BigDecimal oldProgress;

    private BigDecimal newProgress;

    private String remark;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private String userName;
}