package com.company.admin.project.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 项目成员。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_project_member")
public class BizProjectMember extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long userId;

    /** MANAGER / MEMBER */
    private String role;

    private LocalDateTime joinedAt;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}