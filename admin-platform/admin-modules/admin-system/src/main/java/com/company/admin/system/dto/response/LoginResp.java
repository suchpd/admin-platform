package com.company.admin.system.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Set;

/**
 * 登录响应。
 */
@Data
@Builder
public class LoginResp {

    private String accessToken;

    private String refreshToken;

    /** 访问令牌有效期（秒） */
    private Long expiresIn;

    private UserInfo user;

    @Data
    @Builder
    public static class UserInfo {
        private Long userId;
        private String username;
        private String nickname;
        private Long deptId;
        private boolean admin;
        private Set<String> roles;
        private Set<String> permissions;
    }
}
