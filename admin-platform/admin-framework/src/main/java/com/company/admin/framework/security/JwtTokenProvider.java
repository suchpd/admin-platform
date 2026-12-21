package com.company.admin.framework.security;

import com.company.admin.framework.config.AdminProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 签发与解析。
 * <p>JWT 载荷只放 tokenId 与 userId，权限集合放 Redis，保证改权限即时生效。</p>
 */
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final AdminProperties properties;

    public JwtTokenProvider(AdminProperties properties) {
        this.properties = properties;
        byte[] secretBytes = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        // 弱密钥直接启动失败，比运行时被爆破安全
        if (secretBytes.length < 32) {
            throw new IllegalStateException("admin.jwt.secret 长度不足 32 字节（256 bit），请修改配置或注入环境变量 JWT_SECRET");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }

    public String createAccessToken(String tokenId, Long userId) {
        return create(tokenId, userId, properties.getJwt().getAccessTokenExpire());
    }

    public String createRefreshToken(String tokenId, Long userId) {
        return create(tokenId, userId, properties.getJwt().getRefreshTokenExpire());
    }

    private String create(String tokenId, Long userId, long expireSeconds) {
        Date now = new Date();
        return Jwts.builder()
                .subject(tokenId)
                .claim("userId", userId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireSeconds * 1000))
                .signWith(key)
                .compact();
    }

    /**
     * 解析并验签，失败抛 JwtException，由调用方决定如何处理。
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
