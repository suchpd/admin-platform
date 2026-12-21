package com.company.admin.framework.security;

import com.company.admin.common.constant.Constants;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 权限校验服务，供 {@code @PreAuthorize("@ss.hasPermi('system:user:add')")} 调用。
 */
@Component("ss")
public class PermissionService {

    /** 是否拥有指定权限 */
    public boolean hasPermi(String permission) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        if (loginUser.isAdmin()) {
            return true;
        }
        Set<String> permissions = loginUser.getPermissions();
        return permissions.contains(Constants.ALL_PERMISSION) || permissions.contains(permission);
    }

    /** 是否拥有其中任意一个权限 */
    public boolean hasAnyPermi(String... permissions) {
        for (String permission : permissions) {
            if (hasPermi(permission)) {
                return true;
            }
        }
        return false;
    }

    /** 是否拥有指定角色 */
    public boolean hasRole(String roleKey) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        return loginUser.isAdmin() || loginUser.getRoleKeys().contains(roleKey);
    }
}
