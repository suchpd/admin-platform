package com.company.admin.api.common;

import lombok.Data;

/**
 * 用户基础信息（只读公共表 sys_user），用于各业务模块补齐展示名。
 */
@Data
public class UserBasic {

    private Long userId;

    private String username;

    private String nickname;
}