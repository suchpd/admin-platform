package com.company.admin.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体，对应 sys_role。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    @TableId(value = "role_id", type = IdType.AUTO)
    private Long roleId;

    private String roleName;

    /** 角色标识，如 admin / manager */
    private String roleKey;

    private Integer roleSort;

    /** 数据范围，取值见 DataScopeType */
    private Integer dataScope;

    /** 0 正常 / 1 停用 */
    private Integer status;

    private String remark;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}
