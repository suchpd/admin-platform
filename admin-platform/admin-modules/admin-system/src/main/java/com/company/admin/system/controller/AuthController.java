package com.company.admin.system.controller;

import com.company.admin.common.core.R;
import com.company.admin.framework.security.LoginUser;
import com.company.admin.system.dto.request.LoginReq;
import com.company.admin.system.dto.request.RefreshTokenReq;
import com.company.admin.system.dto.response.LoginResp;
import com.company.admin.system.dto.response.RouterResp;
import com.company.admin.system.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 认证接口。
 */
@Tag(name = "认证管理")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "账号密码登录")
    @PostMapping("/login")
    public R<LoginResp> login(@Valid @RequestBody LoginReq req) {
        return R.ok(authService.login(req));
    }

    @Operation(summary = "刷新访问令牌")
    @PostMapping("/refresh")
    public R<LoginResp> refresh(@Valid @RequestBody RefreshTokenReq req) {
        return R.ok(authService.refresh(req.getRefreshToken()));
    }

    @Operation(summary = "当前登录用户信息与权限集合")
    @GetMapping("/info")
    public R<LoginUser> info() {
        return R.ok(authService.currentLoginUser());
    }

    @Operation(summary = "当前用户动态路由树")
    @GetMapping("/routers")
    public R<List<RouterResp>> routers() {
        return R.ok(authService.buildRouters());
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public R<Void> logout() {
        authService.logout();
        return R.ok();
    }
}
