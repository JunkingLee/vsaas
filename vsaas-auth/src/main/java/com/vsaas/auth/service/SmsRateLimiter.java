package com.vsaas.auth.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码发送限流：按手机号与按来源 IP 两个维度分别计数。
 *
 * 与 LoginAttemptService 同为内存实现，单实例有效；多实例部署请在网关层
 * （APISIX limit-count）同时限流。
 */
@Component
public class SmsRateLimiter {

    static final int MAX_PER_PHONE = 5;
    static final int MAX_PER_IP = 20;
    static final long WINDOW_MS = 60 * 60 * 1000L;
    private static final int MAX_ENTRIES = 50_000;

    private static final class Counter {
        int count;
        long windowStart;
    }

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    /** 返回 true 表示当前被限流 */
    public boolean isLimited(String phone, String ip) {
        return over("p:" + phone, MAX_PER_PHONE) || over("i:" + ip, MAX_PER_IP);
    }

    public void record(String phone, String ip) {
        if (counters.size() > MAX_ENTRIES) evictExpired();
        bump("p:" + phone);
        bump("i:" + ip);
    }

    private boolean over(String key, int max) {
        Counter c = counters.get(key);
        if (c == null) return false;
        synchronized (c) {
            if (System.currentTimeMillis() - c.windowStart > WINDOW_MS) return false;
            return c.count >= max;
        }
    }

    private void bump(String key) {
        Counter c = counters.computeIfAbsent(key, k -> new Counter());
        synchronized (c) {
            long now = System.currentTimeMillis();
            if (now - c.windowStart > WINDOW_MS) {
                c.windowStart = now;
                c.count = 0;
            }
            c.count++;
        }
    }

    private void evictExpired() {
        long now = System.currentTimeMillis();
        counters.entrySet().removeIf(e -> now - e.getValue().windowStart > WINDOW_MS);
    }
}
