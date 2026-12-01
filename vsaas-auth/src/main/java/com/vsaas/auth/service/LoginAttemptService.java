package com.vsaas.auth.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录防暴力破解：按用户名与按来源 IP 两个维度分别计数，窗口内失败超限即锁定。
 * 内存实现，单实例有效；多实例部署请在网关层（APISIX limit-count）同时限流。
 */
@Component
public class LoginAttemptService {

    static final int MAX_PER_USER = 5;
    static final int MAX_PER_IP = 30;
    static final long WINDOW_MS = 15 * 60 * 1000L;
    private static final int MAX_ENTRIES = 50_000;

    private static final class Counter {
        int fails;
        long windowStart;
    }

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    /** 返回 true 表示当前被锁定 */
    public boolean isLocked(String username, String ip) {
        return over("u:" + username.toLowerCase(), MAX_PER_USER) || over("i:" + ip, MAX_PER_IP);
    }

    public void recordFailure(String username, String ip) {
        if (counters.size() > MAX_ENTRIES) evictExpired();
        bump("u:" + username.toLowerCase());
        bump("i:" + ip);
    }

    public void recordSuccess(String username) {
        counters.remove("u:" + username.toLowerCase());
    }

    private boolean over(String key, int max) {
        Counter c = counters.get(key);
        if (c == null) return false;
        synchronized (c) {
            if (System.currentTimeMillis() - c.windowStart > WINDOW_MS) return false;
            return c.fails >= max;
        }
    }

    private void bump(String key) {
        Counter c = counters.computeIfAbsent(key, k -> new Counter());
        synchronized (c) {
            long now = System.currentTimeMillis();
            if (now - c.windowStart > WINDOW_MS) {
                c.windowStart = now;
                c.fails = 0;
            }
            c.fails++;
        }
    }

    private void evictExpired() {
        long now = System.currentTimeMillis();
        counters.entrySet().removeIf(e -> now - e.getValue().windowStart > WINDOW_MS);
    }
}
