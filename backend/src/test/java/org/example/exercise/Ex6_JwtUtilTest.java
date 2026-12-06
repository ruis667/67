package org.example.exercise;

import org.example.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 这个测试不启动 Spring，直接 new JwtUtil()，跑得很快。
 */
@DisplayName("练习6：JwtUtil 生成与解析 token")
class Ex6_JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil();

    @Test
    @DisplayName("生成的 token 由三段组成：header.payload.signature")
    void tokenHasThreeParts() {
        String token = jwtUtil.generateToken("alice");
        assertNotNull(token, "generateToken 返回了 null");
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    @DisplayName("payload 中的 sub 字段是用户名（payload 只是 Base64，不是加密！）")
    void payloadContainsSubject() {
        String token = jwtUtil.generateToken("alice");
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertTrue(payload.contains("\"sub\":\"alice\""), "payload 内容：" + payload);
        assertTrue(payload.contains("\"exp\""), "payload 中应该包含过期时间 exp：" + payload);
    }

    @Test
    @DisplayName("extractUsername 能从 token 中取回用户名")
    void extractUsername() {
        String token = jwtUtil.generateToken("bob");
        assertEquals("bob", jwtUtil.extractUsername(token));
    }

    @Test
    @DisplayName("正常的 token 校验通过")
    void validToken() {
        assertTrue(jwtUtil.validateToken(jwtUtil.generateToken("carol")));
    }

    @Test
    @DisplayName("签名被篡改的 token 校验失败（且不抛异常）")
    void tamperedSignature() {
        String token = jwtUtil.generateToken("dave");
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');
        assertFalse(jwtUtil.validateToken(tampered));
    }

    @Test
    @DisplayName("偷偷修改 payload（把用户名改成 admin）的 token 校验失败")
    void tamperedPayload() {
        String[] parts = jwtUtil.generateToken("eve").split("\\.");
        String fakePayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin\"}".getBytes(StandardCharsets.UTF_8));
        assertFalse(jwtUtil.validateToken(parts[0] + "." + fakePayload + "." + parts[2]));
    }

    @Test
    @DisplayName("乱写的字符串 / 空字符串校验失败（且不抛异常）")
    void garbage() {
        assertFalse(jwtUtil.validateToken("abc.def.ghi"));
        assertFalse(jwtUtil.validateToken("not-a-jwt"));
        assertFalse(jwtUtil.validateToken(""));
    }
}
