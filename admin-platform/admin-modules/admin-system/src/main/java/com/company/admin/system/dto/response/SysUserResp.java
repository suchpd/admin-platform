package com.company.admin.system.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户列表行。严禁包含 password 字段。
 */
@Data
public class SysUserResp {

    private Long userId;

    private String username;

    private String nickname;

    private Long deptId;

    private String deptName;

    private String phone;

    private String email;

    private Integer sex;

    private Integer status;

    private LocalDateTime createTime;
}
