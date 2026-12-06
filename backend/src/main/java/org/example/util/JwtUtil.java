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

/**
 * 练习6：JWT 工具类（自学内容）
 *
 * ★ 开始写代码之前，请先阅读 docs/JWT自学指南.md 的第 1～4 节。
 *
 * 本项目使用的 JWT 库是 jjwt 0.12.3（已经在 pom.xml 中引入）。
 * ⚠ 注意：网上很多教程用的是 jjwt 0.9 的老写法，例如
 *     setSubject(...)、signWith(SignatureAlgorithm.HS256, key)、parseClaimsJws(...)
 *   这些在 0.12 里已经过时或删除了，照抄会报错或出现删除线。
 *   请以 jjwt 官方 README 为准：https://github.com/jwtk/jjwt
 */
@Component
public class JwtUtil {

    // 签名用的密钥。HS256 算法要求密钥至少 256 位（32 个字节）。
    // 思考：如果别人知道了这个密钥，会发生什么？真实项目中应该把它放在哪里？
    private static final String SECRET_KEY = "mySecretKeyForJWTTokenGenerationAndValidation12345678901234567890";

    // token 有效期：24 小时（单位：毫秒）
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000L;

    /** 把字符串密钥转换成 jjwt 需要的 SecretKey 对象（已写好） */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));
    }

    // =====================================================================
    // 练习6-1：生成 token
    // ---------------------------------------------------------------------
    // 生成的 token 的 payload 部分需要包含：
    //   - sub（subject，主题）：用户名
    //   - iat（issued at，签发时间）：当前时间
    //   - exp（expiration，过期时间）：当前时间 + EXPIRATION_TIME
    // 最后用 getSigningKey() 签名，并压缩成字符串。
    //
    // 你会用到的 jjwt 方法（按调用顺序）：
    //   Jwts.builder()  →  .subject(...)  →  .issuedAt(...)  →  .expiration(...)
    //   →  .signWith(...)  →  .compact()
    //
    // 自测：把生成的 token 粘贴到 https://jwt.io 上，
    //      看看 HEADER 和 PAYLOAD 里分别有什么。
    // =====================================================================
    public String generateToken(String username) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)                                        // sub：用户名
                .issuedAt(now)                                            // iat：签发时间
                .expiration(new Date(now.getTime() + EXPIRATION_TIME))    // exp：过期时间
                .signWith(getSigningKey())                                // 用 HS256 密钥签名
                .compact();                                               // 压缩成 header.payload.signature
    }

    // =====================================================================
    // 练习6-2：解析 token，取出里面的全部信息（Claims）
    // ---------------------------------------------------------------------
    // 你会用到的 jjwt 方法（按调用顺序）：
    //   Jwts.parser()  →  .verifyWith(签名密钥)  →  .build()
    //   →  .parseSignedClaims(token)  →  .getPayload()
    //
    // 重点：parseSignedClaims 在解析的同时会自动做两件事：
    //   ① 校验签名，被篡改就抛异常
    //   ② 检查 exp，过期了就抛异常
    // =====================================================================
    private Claims extractAllClaims(String token) {
        // parseSignedClaims 会同时校验签名和 exp：被篡改或过期都会抛 JwtException
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // =====================================================================
    // 练习6-3：从 token 中取出用户名
    // ---------------------------------------------------------------------
    // 提示：用户名在生成时放在了 subject 里，调用 extractAllClaims 后取出即可。
    // =====================================================================
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    // =====================================================================
    // 练习6-4：校验 token 是否有效
    // ---------------------------------------------------------------------
    // 签名正确且没有过期 → 返回 true
    // 被篡改、已过期、格式乱写、空字符串 → 返回 false（注意：不能把异常抛出去）
    //
    // 提示：利用练习6-2 的结论，调用 extractAllClaims，
    //      用 try-catch 捕获 JwtException 和 IllegalArgumentException。
    //
    // 思考：payload 只是 Base64 编码，任何人都能解码看到内容。
    //      那为什么别人不能把 payload 里的用户名改成 admin 来冒充管理员？
    // =====================================================================
    public boolean validateToken(String token) {
        // 校验失败一律返回 false，绝不把异常抛给调用方：
        //   JwtException            —— 签名不对 / 已过期 / 格式不对
        //   IllegalArgumentException —— token 为 null 或空字符串
        try {
            // 先检查签名是不是"规范"的 Base64URL 编码，再验签。
            // 原因：Base64 的末尾补位不唯一 —— 改掉签名的最后一个字符，有可能解码出
            //      完全相同的签名字节，jjwt 会认为它合法。这种非规范编码一律当作被篡改。
            if (!hasCanonicalSignature(token)) {
                return false;
            }
            extractAllClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /** 签名部分解码后再编码，必须和原文一字不差（否则就是非规范的 Base64URL 编码） */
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
