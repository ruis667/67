package org.example;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.example.support.ApiTestSupport;
import org.example.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 密码和密钥不能写死在代码里、更不能提交到仓库（任务书 5.1 与扣分项）。
 * 这里验证 JWT 密钥确实来自配置，并且只有用这把密钥签发的 token 才有效。
 */
@DisplayName("配置安全：JWT 密钥来自配置，不写死在代码里")
class SecretsConfigTest extends ApiTestSupport {

    @Autowired
    private Environment environment;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("签名密钥来自配置项 JWT_SECRET，长度满足 HS256 要求")
    void secretComesFromConfigNotCode() {
        String secret = environment.getProperty("jwt.secret");
        String source = environment.getProperty("JWT_SECRET");

        assertNotNull(secret, "没有配置 jwt.secret");
        assertFalse(secret.isBlank(), "jwt.secret 不能为空");
        assertEquals(source, secret, "jwt.secret 应该原样取自 JWT_SECRET");
        assertTrue(secret.getBytes(StandardCharsets.UTF_8).length >= 32, "HS256 要求密钥至少 32 个字符");
    }

    @Test
    @DisplayName("用别的密钥签发的 token → 401（密钥不在手里就伪造不出有效登录）")
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        byte[] random = new byte[48];
        new SecureRandom().nextBytes(random);
        String anotherKey = Base64.getEncoder().encodeToString(random);
        assertNotEquals(environment.getProperty("jwt.secret"), anotherKey);

        Date now = new Date();
        String forged = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("admin")
                .claim("role", "ADMIN")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 60 * 60 * 1000L))
                .signWith(Keys.hmacShaKeyFor(anotherKey.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertEquals(401, getJson("/auth/current", forged).getResponse().getStatus(),
                "用别的密钥签发的 token 竟然能通过校验");
    }

    @Test
    @DisplayName("用配置里的密钥正常签发的 token 可以解析出用户信息")
    void currentSecretStillWorks() {
        String token = jwtUtil.generateToken("customer", "CUSTOMER");

        assertEquals("customer", jwtUtil.extractUsername(token));
        assertEquals("CUSTOMER", jwtUtil.extractRole(token));
        assertNotNull(jwtUtil.extractJti(token));
    }
}
