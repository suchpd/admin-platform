package com.company.admin.framework.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 登录用户上下文。缓存于 Redis，JWT 中只携带 tokenId。
 */
@Data
@NoArgsConstructor
public class LoginUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long deptId;
    private String username;
    private String nickname;

    /** 是否超级管理员 */
    private boolean admin;

    /** 角色标识集合，如 admin、manager */
    private Set<String> roleKeys = new HashSet<>();

    /** 权限标识集合，如 system:user:add */
    private Set<String> permissions = new HashSet<>();

    /** 角色明细，数据权限需要 roleId 与 dataScope */
    private List<RoleInfo> roles = new ArrayList<>();

    /** 本次会话标识，对应 Redis Key: login_token:{tokenId} */
    private String tokenId;

    /** 本次会话配套的刷新令牌标识，对应 Redis Key: refresh_token:{refreshId}，登出时一并作废 */
    private String refreshId;

    /** 登录时间戳 */
    private Long loginTime;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoleInfo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private Long roleId;
        private String roleKey;
        /** 数据范围，见 DataScopeType */
        private Integer dataScope;
    }
}
