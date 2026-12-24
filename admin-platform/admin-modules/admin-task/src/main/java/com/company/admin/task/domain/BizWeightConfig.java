package com.company.admin.task.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权重/进度配置。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_weight_config")
public class BizWeightConfig extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String configType;

    private String configKey;

    private String configValue;

    private String configLevel;

    private Long targetId;

    private String description;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}