package org.example.campusclubmanagement.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 */
@Component
public class JwtUtil {

    /** Token 中版本号声明的键名 */
    private static final String CLAIM_VERSION = "ver";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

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
