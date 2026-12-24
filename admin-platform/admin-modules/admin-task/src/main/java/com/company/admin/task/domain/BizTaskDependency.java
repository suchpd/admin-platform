package com.company.admin.task.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 任务依赖：task_id 依赖 predecessor_id。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_task_dependency")
public class BizTaskDependency extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;

    private Long predecessorId;

    private String type;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private String taskTitle;

    @TableField(exist = false)
    private String predecessorTitle;

    @TableField(exist = false)
    private String taskStatus;

    @TableField(exist = false)
    private String predecessorStatus;
}