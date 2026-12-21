package com.company.admin.system.service;

import com.company.admin.framework.security.LoginUser;
import com.company.admin.system.dto.request.LoginReq;
import com.company.admin.system.dto.response.LoginResp;
import com.company.admin.system.dto.response.RouterResp;

import java.util.List;

/**
 * 认证服务。
 */
public interface AuthService {

    /** 账号密码登录 */
    LoginResp login(LoginReq req);

    /** 刷新令牌换新令牌，旧的刷新令牌立即失效 */
    LoginResp refresh(String refreshToken);

    /** 退出登录，清除会话 */
    void logout();

    /** 当前登录用户 */
    LoginUser currentLoginUser();

    /** 构建当前用户的动态路由树 */
    List<RouterResp> buildRouters();
}
