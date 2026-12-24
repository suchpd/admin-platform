package com.company.admin.task.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 跨团队依赖。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_cross_team_dependency")
public class BizCrossTeamDependency extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long taskId;

    private Long fromTeamId;

    private Long toTeamId;

    private String description;

    /** PENDING / CONFIRMED / REJECTED */
    private String status;

    private String handledBy;

    private LocalDateTime handledAt;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private String taskTitle;

    @TableField(exist = false)
    private String fromTeamName;

    @TableField(exist = false)
    private String toTeamName;
}