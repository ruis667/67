package org.example.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 工具：签发 / 解析 / 校验。
 *
 * token 里放三样东西：
 *   sub  用户名
 *   jti  唯一 id（退出登录时用来作废这一枚 token）
 *   role 角色（只用于前端展示，真正的权限永远以数据库为准）
 */
@Component
public class JwtUtil {

    private static final String SECRET_KEY = "mySecretKeyForJWTTokenGenerationAndValidation12345678901234567890";
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000L;   // 24 小时

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String username, String role) {
        Date now = new Date();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())                          // jti：唯一 id，退出时作废
                .subject(username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + EXPIRATION_TIME))
                .signWith(getSigningKey())
                .compact();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractJti(String token) {
        return extractAllClaims(token).getId();
    }

    public String extractRole(String token) {
        Object role = extractAllClaims(token).get("role");
        return role == null ? null : role.toString();
    }

    /** 过期时间（毫秒时间戳），用于清理已作废 token 的记录 */
    public long extractExpirationMillis(String token) {
        Date exp = extractAllClaims(token).getExpiration();
        return exp == null ? System.currentTimeMillis() + EXPIRATION_TIME : exp.getTime();
    }

    public boolean validateToken(String token) {
        try {
            // Base64 末尾补位不唯一：改掉签名的最后一个字符有可能解码出同样的字节，
            // 这里先校验「规范编码」，再验签。
            if (!hasCanonicalSignature(token)) {
                return false;
            }
            extractAllClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private boolean hasCanonicalSignature(String token) {
        if (token == null) {
            return false;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3 || parts[2].isEmpty()) {
            return false;
        }
        String canonical = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(Base64.getUrlDecoder().decode(parts[2]));
        return canonical.equals(parts[2]);
    }
}
