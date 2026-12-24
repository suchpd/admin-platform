package com.company.admin.system.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑用户请求。
 */
@Data
public class SysUserUpdateReq {

    @NotBlank(message = "姓名不能为空")
    @Size(max = 30, message = "姓名长度不能超过 30")
    private String nickname;

    private Long deptId;

    @Email(message = "邮箱格式不正确")
    private String email;

    private String phone;

    private Integer sex;

    /** 0 正常 / 1 停用 */
    private Integer status;

    private String remark;
}