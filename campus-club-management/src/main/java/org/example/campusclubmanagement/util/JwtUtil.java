package org.example.campusclubmanagement.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JWT 工具类
 */
@Component
public class JwtUtil {

    /** Token 中版本号声明的键名 */
    private static final String CLAIM_VERSION = "ver";

    /** 密钥最小字节数 */
    private static final int MIN_SECRET_BYTES = 32;

    /** 示例占位符，命中则拒绝启动 */
    private static final List<String> PLACEHOLDER_SECRETS = List.of(
            "请修改为随机字符串至少32位",
            "请修改为随机字符串",
            "changeme",
            "change-me",
            "your-secret",
            "your_secret",
            "secret",
            "default-secret"
    );

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

    /**
     * 启动时校验密钥，配置不安全时直接启动失败
     */
    @PostConstruct
    public void validateSecret() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT密钥未配置：请设置环境变量 JWT_SECRET（至少32位随机字符串）");
        }
        String trimmed = secret.trim();
        if (PLACEHOLDER_SECRETS.stream().anyMatch(placeholder -> placeholder.equalsIgnoreCase(trimmed))) {
            throw new IllegalStateException(
                    "JWT密钥不能使用示例占位符：请设置环境变量 JWT_SECRET（至少32位随机字符串）");
        }
        int byteLength = trimmed.getBytes(StandardCharsets.UTF_8).length;
        if (byteLength < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT密钥长度不足：当前 " + byteLength + " 字节，至少需要 " + MIN_SECRET_BYTES
                            + " 字节，请设置环境变量 JWT_SECRET");
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成Token，附带用户当前的 tokenVersion
     */
    public String generateToken(Long userId, String username, Integer tokenVersion) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put(CLAIM_VERSION, tokenVersion == null ? 0 : tokenVersion);

        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 解析Token，调用方应复用返回的 Claims 避免重复解析
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 读取Token中的版本号，旧Token没有该声明时返回 null
     */
    public Integer getVersion(Claims claims) {
        if (claims == null) {
            return null;
        }
        Object version = claims.get(CLAIM_VERSION);
        if (version instanceof Number number) {
            return number.intValue();
        }
        return null;
    }
}
