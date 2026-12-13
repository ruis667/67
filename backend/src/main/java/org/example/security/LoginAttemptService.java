package org.example.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败计数：同一账号连续失败 5 次后锁定 10 分钟（返回 429）。
 * 登录成功后清零。内存实现，重启服务即清空 —— 课程作业场景足够；
 * 生产环境应放 Redis 并配合验证码。
 */
@Component
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 10 * 60 * 1000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    private static class Attempt {
        int count;
        long lockedUntil;
    }

    public boolean isLocked(String username) {
        Attempt a = attempts.get(username);
        if (a == null) {
            return false;
        }
        if (a.lockedUntil > System.currentTimeMillis()) {
            return true;
        }
        if (a.lockedUntil > 0) {
            attempts.remove(username);   // 锁定期已过，重新开始计数
        }
        return false;
    }

    public void onFailure(String username) {
        Attempt a = attempts.computeIfAbsent(username, k -> new Attempt());
        a.count += 1;
        if (a.count >= MAX_ATTEMPTS) {
            a.lockedUntil = System.currentTimeMillis() + LOCK_MILLIS;
        }
    }

    public void onSuccess(String username) {
        attempts.remove(username);
    }

    public int remaining(String username) {
        Attempt a = attempts.get(username);
        return a == null ? MAX_ATTEMPTS : Math.max(0, MAX_ATTEMPTS - a.count);
    }
}
