package com.company.admin.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户实体，对应 sys_user。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;

    private Long deptId;

    private String username;

    private String nickname;

    private String email;

    private String phone;

    private Integer sex;

    private String avatar;

    /** BCrypt 密文，任何查询接口都不得返回该字段 */
    private String password;

    /** 0 正常 / 1 停用 */
    private Integer status;

    private String loginIp;

    private LocalDateTime loginDate;

    private LocalDateTime pwdUpdateTime;

    private String remark;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}
