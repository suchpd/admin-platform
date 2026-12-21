package com.company.admin.framework.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.Set;

/**
 * 登录上下文读取工具。业务代码获取当前用户统一走这里，不要自己碰 SecurityContextHolder。
 */
public final class LoginHelper {

    private LoginHelper() {
    }

    public static LoginUser getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser;
        }
        return null;
    }

    public static Long getUserId() {
        LoginUser user = getLoginUser();
        return user == null ? null : user.getUserId();
    }

    public static Long getDeptId() {
        LoginUser user = getLoginUser();
        return user == null ? null : user.getDeptId();
    }

    public static String getUsername() {
        LoginUser user = getLoginUser();
        return user == null ? "system" : user.getUsername();
    }

    public static boolean isAdmin() {
        LoginUser user = getLoginUser();
        return user != null && user.isAdmin();
    }

    public static Set<String> getPermissions() {
        LoginUser user = getLoginUser();
        return user == null ? Collections.emptySet() : user.getPermissions();
    }
}
