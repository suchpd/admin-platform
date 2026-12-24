package com.company.admin.project.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/**
 * 项目模块（最多 4 级，level=4 为末级）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_module")
public class BizModule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long parentId;

    private String name;

    /** 1/2/3/4，4 为末级 */
    private Integer level;

    private String phase;

    private String description;

    private Integer sortOrder;

    private BigDecimal progress;

    private Integer totalTasks;

    private Integer completedTasks;

    private BigDecimal totalHours;

    private BigDecimal completedHours;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private List<BizModule> children;
}