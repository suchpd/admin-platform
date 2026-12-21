package com.company.admin.system.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 新增用户请求。
 */
@Data
public class SysUserCreateReq {

    @NotBlank(message = "账号不能为空")
    @Size(min = 3, max = 30, message = "账号长度需在 3-30 之间")
    private String username;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 30, message = "姓名长度不能超过 30")
    private String nickname;

    @NotBlank(message = "初始密码不能为空")
    @Size(min = 8, max = 64, message = "密码长度需在 8-64 之间")
    private String password;

    private Long deptId;

    @Email(message = "邮箱格式不正确")
    private String email;

    private String phone;

    private Integer sex;

    /** 0 正常 / 1 停用 */
    private Integer status = 0;

    /** 分配的角色ID */
    private List<Long> roleIds;

    private String remark;
}
