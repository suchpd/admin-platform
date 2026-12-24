package com.company.admin.system.dto.response;

import lombok.Data;

/**
 * 用户下拉选项。
 */
@Data
public class SysUserOptionResp {

    private Long userId;

    private String username;

    private String nickname;

    private Long deptId;
}