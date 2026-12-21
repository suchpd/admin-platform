package com.company.admin.framework.security;

import com.company.admin.common.constant.Constants;
import com.company.admin.framework.config.AdminProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 令牌管理：JWT 负责携带标识，Redis 负责存储会话上下文。
 */
@Component
@RequiredArgsConstructor
public class TokenService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AdminProperties properties;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 创建会话并签发访问令牌。
     *
     * @return accessToken
     */
    public String createAccessToken(LoginUser loginUser) {
        String tokenId = UUID.randomUUID().toString().replace("-", "");
        loginUser.setTokenId(tokenId);
        loginUser.setLoginTime(System.currentTimeMillis());
        save(Constants.LOGIN_TOKEN_PREFIX, tokenId, loginUser, properties.getJwt().getAccessTokenExpire());
        return jwtTokenProvider.createAccessToken(tokenId, loginUser.getUserId());
    }

    /**
     * 创建刷新令牌，单独存一份，与访问令牌解耦。
     *
     * <p>刷新令牌 ID 必须回写到登录用户对象里，否则登出时无法定位并作废它。
     * 写回后同步覆盖一次访问会话缓存，保证 login_token:{tokenId} 与刷新令牌一致。</p>
     */
    public String createRefreshToken(LoginUser loginUser) {
        String refreshId = UUID.randomUUID().toString().replace("-", "");
        loginUser.setRefreshId(refreshId);
        save(Constants.REFRESH_TOKEN_PREFIX, refreshId, loginUser, properties.getJwt().getRefreshTokenExpire());
        if (StringUtils.hasText(loginUser.getTokenId())) {
            save(Constants.LOGIN_TOKEN_PREFIX, loginUser.getTokenId(), loginUser,
                    properties.getJwt().getAccessTokenExpire());
        }
        return jwtTokenProvider.createRefreshToken(refreshId, loginUser.getUserId());
    }

    public LoginUser getLoginUser(String tokenId) {
        return read(Constants.LOGIN_TOKEN_PREFIX, tokenId);
    }

    public LoginUser getByRefreshToken(String refreshId) {
        return read(Constants.REFRESH_TOKEN_PREFIX, refreshId);
    }

    /** 权限变更后刷新缓存，避免等 token 过期 */
    public void refresh(LoginUser loginUser) {
        if (loginUser == null || !StringUtils.hasText(loginUser.getTokenId())) {
            return;
        }
        save(Constants.LOGIN_TOKEN_PREFIX, loginUser.getTokenId(), loginUser,
                properties.getJwt().getAccessTokenExpire());
    }

    public void deleteAccessToken(String tokenId) {
        if (StringUtils.hasText(tokenId)) {
            redisTemplate.delete(Constants.LOGIN_TOKEN_PREFIX + tokenId);
        }
    }

    public void deleteRefreshToken(String refreshId) {
        if (StringUtils.hasText(refreshId)) {
            redisTemplate.delete(Constants.REFRESH_TOKEN_PREFIX + refreshId);
        }
    }

    /**
     * 角色的功能权限或数据范围变更后，把绑定该角色的在线会话全部作废，
     * 强制对应用户重新登录以加载新权限。避免出现"改了权限但线上还是老样子"。
     * <p>用 SCAN 而不是 KEYS，避免大 key 空间下阻塞 Redis。</p>
     *
     * @param roleId 角色 ID
     * @return 被清理的令牌数（访问令牌 + 刷新令牌）
     */
    @SneakyThrows
    public int kickUsersByRoleId(Long roleId) {
        if (roleId == null) {
            return 0;
        }
        return kickBy(user -> user.getRoles() != null
                && user.getRoles().stream().anyMatch(role -> Objects.equals(role.getRoleId(), roleId)));
    }

    /**
     * 指定用户的角色变更后作废其全部在线会话。
     *
     * @param userId 用户 ID
     * @return 被清理的令牌数（访问令牌 + 刷新令牌）
     */
    @SneakyThrows
    public int kickUser(Long userId) {
        if (userId == null) {
            return 0;
        }
        return kickBy(user -> Objects.equals(user.getUserId(), userId));
    }

    /**
     * 按条件清理会话。
     *
     * <p><b>访问令牌和刷新令牌都要删。</b>只删访问令牌的话，用户拿刷新令牌
     * 换一次就能拿到新的访问令牌，"强制下线"会被绕过。</p>
     */
    private int kickBy(Predicate<LoginUser> matcher) {
        int affected = 0;
        for (String prefix : List.of(Constants.LOGIN_TOKEN_PREFIX, Constants.REFRESH_TOKEN_PREFIX)) {
            for (String key : scanKeys(prefix)) {
                LoginUser user = readKey(key);
                if (user != null && matcher.test(user)) {
                    redisTemplate.delete(key);
                    affected++;
                }
            }
        }
        return affected;
    }

    /** SCAN 出指定前缀的全部 Key，避免用 KEYS 阻塞 Redis */
    private List<String> scanKeys(String prefix) {
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions()
                .match(prefix + "*")
                .count(200)
                .build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            cursor.forEachRemaining(keys::add);
        }
        return keys;
    }

    @SneakyThrows
    private LoginUser readKey(String key) {
        String json = redisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(json)) {
            return null;
        }
        return objectMapper.readValue(json, LoginUser.class);
    }

    @SneakyThrows
    private void save(String prefix, String id, LoginUser loginUser, long expireSeconds) {
        String json = objectMapper.writeValueAsString(loginUser);
        redisTemplate.opsForValue().set(prefix + id, json, Duration.ofSeconds(expireSeconds));
    }

    @SneakyThrows
    private LoginUser read(String prefix, String id) {
        String json = redisTemplate.opsForValue().get(prefix + id);
        if (!StringUtils.hasText(json)) {
            return null;
        }
        return objectMapper.readValue(json, LoginUser.class);
    }
}
