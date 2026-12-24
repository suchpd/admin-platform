package com.company.admin.task.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 迭代。状态：planning / ongoing / ended（小写存储）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_iteration")
public class BizIteration extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private String name;

    private String description;

    private LocalDate startDate;

    private LocalDate endDate;

    private String status;

    private Long prevIterId;

    private Long nextIterId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String closedBy;

    private LocalDateTime closedAt;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}