package com.company.admin.system.service.impl;

import com.company.admin.common.constant.Constants;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.common.util.TreeUtils;
import com.company.admin.framework.config.AdminProperties;
import com.company.admin.framework.security.JwtTokenProvider;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.framework.security.LoginUser;
import com.company.admin.framework.security.TokenService;
import com.company.admin.system.domain.SysMenu;
import com.company.admin.system.domain.SysRole;
import com.company.admin.system.domain.SysUser;
import com.company.admin.system.dto.request.LoginReq;
import com.company.admin.system.dto.response.LoginResp;
import com.company.admin.system.dto.response.RouterResp;
import com.company.admin.system.mapper.SysMenuMapper;
import com.company.admin.system.mapper.SysRoleMapper;
import com.company.admin.system.mapper.SysUserMapper;
import com.company.admin.system.service.AuthService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 认证服务实现。
 *
 * <p>登录流程：校验锁定状态 → 校验密码 → 装配权限上下文 → 写 Redis → 签发双令牌。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final JwtTokenProvider jwtTokenProvider;
    private final AdminProperties properties;
    private final StringRedisTemplate redisTemplate;

    @Override
    public LoginResp login(LoginReq req) {
        checkLocked(req.getUsername());

        SysUser user = userMapper.selectByUsername(req.getUsername());
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            recordLoginFail(req.getUsername());
            throw new BizException(ResultCode.LOGIN_FAIL);
        }
        if (!Objects.equals(user.getStatus(), Constants.STATUS_NORMAL)) {
            throw new BizException(ResultCode.ACCOUNT_DISABLED);
        }
        clearLoginFail(req.getUsername());

        LoginUser loginUser = buildLoginUser(user);
        String accessToken = tokenService.createAccessToken(loginUser);
        String refreshToken = tokenService.createRefreshToken(loginUser);

        // 记录最后登录信息，失败不影响登录本身
        try {
            SysUser update = new SysUser();
            update.setUserId(user.getUserId());
            update.setLoginDate(java.time.LocalDateTime.now());
            userMapper.updateById(update);
        } catch (Exception e) {
            log.warn("更新登录信息失败: userId={}", user.getUserId(), e);
        }

        return buildResp(loginUser, accessToken, refreshToken);
    }

    @Override
    public LoginResp refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtTokenProvider.parse(refreshToken);
        } catch (Exception e) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        String refreshId = claims.getSubject();
        LoginUser loginUser = tokenService.getByRefreshToken(refreshId);
        if (loginUser == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        // 刷新令牌一次性使用，用完立即作废，防止重放
        tokenService.deleteRefreshToken(refreshId);

        // 刷新前签发的访问令牌必须一起作废，否则会在 Redis 里留下仍可用的旧会话
        String oldTokenId = loginUser.getTokenId();
        String accessToken = tokenService.createAccessToken(loginUser);
        tokenService.deleteAccessToken(oldTokenId);
        String newRefreshToken = tokenService.createRefreshToken(loginUser);
        return buildResp(loginUser, accessToken, newRefreshToken);
    }

    @Override
    public void logout() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return;
        }
        // 访问令牌和刷新令牌都要作废，只删前者的话用户拿刷新令牌还能换出新令牌
        tokenService.deleteAccessToken(loginUser.getTokenId());
        tokenService.deleteRefreshToken(loginUser.getRefreshId());
    }

    @Override
    public LoginUser currentLoginUser() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    @Override
    public List<RouterResp> buildRouters() {
        LoginUser loginUser = currentLoginUser();
        List<SysMenu> menus = loginUser.isAdmin()
                ? menuMapper.selectAllMenus()
                : menuMapper.selectMenusByUserId(loginUser.getUserId());

        List<SysMenu> tree = TreeUtils.build(menus,
                SysMenu::getMenuId,
                SysMenu::getParentId,
                SysMenu::getChildren,
                SysMenu::setChildren,
                0L);

        return tree.stream().map(this::toRouter).toList();
    }

    // ==================== 私有方法 ====================

    private LoginUser buildLoginUser(SysUser user) {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getUserId());
        loginUser.setDeptId(user.getDeptId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());

        List<SysRole> roles = roleMapper.selectRolesByUserId(user.getUserId());
        // roleId=1 是初始化脚本创建的内置超管角色；即便 role_key 被直接改库改坏，也能兜底识别
        boolean admin = Objects.equals(user.getUserId(), Constants.SUPER_ADMIN_USER_ID)
                || roles.stream().anyMatch(r -> Constants.SUPER_ADMIN_ROLE_KEY.equals(r.getRoleKey()))
                || roles.stream().anyMatch(r -> Objects.equals(r.getRoleId(), Constants.SUPER_ADMIN_ROLE_ID));

        loginUser.setAdmin(admin);
        loginUser.setRoles(roles.stream()
                .map(r -> new LoginUser.RoleInfo(r.getRoleId(), r.getRoleKey(), r.getDataScope()))
                .toList());
        loginUser.setRoleKeys(roles.stream().map(SysRole::getRoleKey).collect(Collectors.toSet()));

        if (admin) {
            loginUser.setPermissions(Set.of(Constants.ALL_PERMISSION));
        } else {
            loginUser.setPermissions(new HashSet<>(menuMapper.selectPermsByUserId(user.getUserId())));
        }
        return loginUser;
    }

    private LoginResp buildResp(LoginUser loginUser, String accessToken, String refreshToken) {
        return LoginResp.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(properties.getJwt().getAccessTokenExpire())
                .user(LoginResp.UserInfo.builder()
                        .userId(loginUser.getUserId())
                        .username(loginUser.getUsername())
                        .nickname(loginUser.getNickname())
                        .deptId(loginUser.getDeptId())
                        .admin(loginUser.isAdmin())
                        .roles(loginUser.getRoleKeys())
                        .permissions(loginUser.getPermissions())
                        .build())
                .build();
    }

    private RouterResp toRouter(SysMenu menu) {
        RouterResp router = new RouterResp();
        router.setName(toRouteName(menu.getPath()));
        router.setPath(menu.getPath());
        router.setComponent(StringUtils.hasText(menu.getComponent()) ? menu.getComponent() : "Layout");

        RouterResp.Meta meta = new RouterResp.Meta();
        meta.setTitle(menu.getMenuName());
        meta.setIcon(menu.getIcon());
        meta.setHidden(Objects.equals(menu.getVisible(), 1));
        meta.setKeepAlive(Boolean.TRUE);
        meta.setPerms(menu.getPerms());
        router.setMeta(meta);

        if (menu.getChildren() != null && !menu.getChildren().isEmpty()) {
            router.setChildren(menu.getChildren().stream().map(this::toRouter).toList());
        }
        return router;
    }

    /** /system/user -> SystemUser */
    private String toRouteName(String path) {
        if (!StringUtils.hasText(path)) {
            return "Unknown";
        }
        StringBuilder sb = new StringBuilder();
        for (String segment : path.split("/")) {
            if (segment.isBlank()) {
                continue;
            }
            sb.append(Character.toUpperCase(segment.charAt(0))).append(segment.substring(1));
        }
        return sb.isEmpty() ? "Unknown" : sb.toString();
    }

    private void checkLocked(String username) {
        String value = redisTemplate.opsForValue().get(Constants.LOGIN_FAIL_PREFIX + username);
        if (value != null && Integer.parseInt(value) >= properties.getSecurity().getLoginFailLockCount()) {
            throw new BizException(ResultCode.ACCOUNT_LOCKED);
        }
    }

    private void recordLoginFail(String username) {
        String key = Constants.LOGIN_FAIL_PREFIX + username;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofMinutes(properties.getSecurity().getLoginFailLockMinutes()));
        }
        if (count != null && count >= properties.getSecurity().getLoginFailLockCount()) {
            throw new BizException(ResultCode.ACCOUNT_LOCKED);
        }
    }

    private void clearLoginFail(String username) {
        redisTemplate.delete(Constants.LOGIN_FAIL_PREFIX + username);
    }
}
