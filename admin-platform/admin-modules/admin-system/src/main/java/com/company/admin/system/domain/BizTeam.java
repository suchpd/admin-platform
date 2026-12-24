package com.company.admin.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 业务团队。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_team")
public class BizTeam extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private Long leaderId;

    private String networkEnv;

    /** ACTIVE / INACTIVE */
    private String status;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}