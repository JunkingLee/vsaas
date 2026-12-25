package com.vsaas.auth.service;

import com.vsaas.auth.config.SmsProperties;
import com.vsaas.common.core.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {

    public static final String PURPOSE_REGISTER = "register";
    public static final String PURPOSE_RESET = "reset";
    /** 手机验证码登录 */
    public static final String PURPOSE_LOGIN = "login";

    private final StringRedisTemplate redis;
    private final SmsProperties props;
    private final SmsSender sender;
    private final SmsRateLimiter limiter;
    private final SecureRandom random = new SecureRandom();

    private static String codeKey(String purpose, String phone) {
        return "vsaas:sms:code:" + purpose + ":" + phone;
    }

    private static String attemptsKey(String purpose, String phone) {
        return "vsaas:sms:attempts:" + purpose + ":" + phone;
    }

    private static String cooldownKey(String purpose, String phone) {
        return "vsaas:sms:cooldown:" + purpose + ":" + phone;
    }

    public static void checkPurpose(String purpose) {
        if (!PURPOSE_REGISTER.equals(purpose) && !PURPOSE_RESET.equals(purpose)
                && !PURPOSE_LOGIN.equals(purpose)) {
            throw new BusinessException(400, "验证码用途不合法");
        }
    }

    public String issue(String phone, String purpose, String ip) {
        checkPurpose(purpose);
        if (limiter.isLimited(phone, ip)) {
            throw new BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }
        if (Boolean.TRUE.equals(redis.hasKey(cooldownKey(purpose, phone)))) {
            throw new BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        redis.opsForValue().set(codeKey(purpose, phone), hash(purpose, phone, code),
                Duration.ofSeconds(props.getTtlSeconds()));
        redis.delete(attemptsKey(purpose, phone));
        redis.opsForValue().set(cooldownKey(purpose, phone), "1",
                Duration.ofSeconds(props.getCooldownSeconds()));
        limiter.record(phone, ip);

        sender.send(phone, code, purpose);
        return code;
    }

    public boolean verify(String phone, String purpose, String code) {
        checkPurpose(purpose);
        String stored = redis.opsForValue().get(codeKey(purpose, phone));
        if (stored == null) {
            return false;
        }
        String attemptsKey = attemptsKey(purpose, phone);
        String attemptsStr = redis.opsForValue().get(attemptsKey);
        int attempts = attemptsStr == null ? 0 : Integer.parseInt(attemptsStr);
        if (attempts >= props.getMaxAttempts()) {
            invalidate(purpose, phone);
            return false;
        }

        if (!constantTimeEquals(stored, hash(purpose, phone, code))) {
            redis.opsForValue().increment(attemptsKey);
            redis.expire(attemptsKey, Duration.ofSeconds(props.getTtlSeconds()));
            return false;
        }
        invalidate(purpose, phone);
        return true;
    }

    private void invalidate(String purpose, String phone) {
        redis.delete(codeKey(purpose, phone));
        redis.delete(attemptsKey(purpose, phone));
    }

    static String hash(String purpose, String phone, String code) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((purpose + ":" + phone + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
