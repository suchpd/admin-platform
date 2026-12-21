package com.company.admin.system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 登录请求。
 */
@Data
public class LoginReq {

    @NotBlank(message = "账号不能为空")
    @Size(max = 30, message = "账号长度不能超过 30")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6-64 之间")
    private String password;

    /** 图形验证码，连续失败达到阈值后必填 */
    private String code;

    /** 验证码标识 */
    private String uuid;
}
