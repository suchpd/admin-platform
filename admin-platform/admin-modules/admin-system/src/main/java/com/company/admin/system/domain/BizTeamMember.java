package com.company.admin.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 团队成员。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_team_member")
public class BizTeamMember extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long teamId;

    private Long userId;

    /** LEADER/DEV/TEST/DESIGN/IMPL/MEMBER */
    private String role;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}