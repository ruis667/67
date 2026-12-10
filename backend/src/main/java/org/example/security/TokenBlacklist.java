package org.example.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 已作废 token 的名单（内存版）。
 *
 * JWT 本身是无状态的，服务端「注销」的唯一做法就是记一笔黑名单：
 *   退出登录时把该 token 的 jti 记下来，并记下它的过期时间；
 *   之后任何请求带着这枚 token 来，过滤器看到 jti 在黑名单里就直接当未登录处理（401）。
 *
 * 真实项目里这层会放 Redis，并设置与 token 相同的过期时间；课程作业用内存 Map +
 * 惰性清理足够，重启服务名单清空（示例场景可接受）。
 */
@Component
public class TokenBlacklist {

    private final Map<String, Long> revoked = new ConcurrentHashMap<>();

    public void revoke(String jti, long expireAtMillis) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        cleanup();
        revoked.put(jti, expireAtMillis);
    }

    public boolean isRevoked(String jti) {
        if (jti == null) {
            return false;
        }
        Long exp = revoked.get(jti);
        if (exp == null) {
            return false;
        }
        if (exp < System.currentTimeMillis()) {
            revoked.remove(jti);
            return false;
        }
        return true;
    }

    /** 惰性清理：顺手把已经过期的记录扔掉，避免内存一直涨 */
    private void cleanup() {
        long now = System.currentTimeMillis();
        revoked.entrySet().removeIf(e -> e.getValue() < now);
    }

    public int size() {
        return revoked.size();
    }
}
