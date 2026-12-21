package com.company.admin.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 部门实体，对应 sys_dept。
 * <p>ancestors 存祖级路径（如 0,100,101），支撑"本部门及以下"一次查询，
 * 父节点变更时必须级联重算所有子孙的 ancestors。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dept")
public class SysDept extends BaseEntity {

    @TableId(value = "dept_id", type = IdType.AUTO)
    private Long deptId;

    private Long parentId;

    private String ancestors;

    private String deptName;

    private String deptCode;

    private Integer orderNum;

    private String leader;

    private String phone;

    private String email;

    /** 0 正常 / 1 停用 */
    private Integer status;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private List<SysDept> children;
}
