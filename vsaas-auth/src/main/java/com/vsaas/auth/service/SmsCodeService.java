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

/**
 * 验证码的生成、存储与校验。
 *
 * 安全约定：
 * - Redis 中只存 SHA-256(用途:手机号:验证码)，不存明文
 * - 同一手机号同一用途同时只有 1 个有效码，发新码即覆盖
 * - 校验失败累计达上限即作废，需重新发送
 * - 校验成功后立即删除（单次有效）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {

    public static final String PURPOSE_REGISTER = "register";
    public static final String PURPOSE_RESET = "reset";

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

    /** 校验用途取值，非法用途直接拒绝，避免键空间被任意字符串撑爆 */
    public static void checkPurpose(String purpose) {
        if (!PURPOSE_REGISTER.equals(purpose) && !PURPOSE_RESET.equals(purpose)) {
            throw new BusinessException(400, "验证码用途不合法");
        }
    }

    /**
     * 生成并下发验证码。
     *
     * @return 验证码明文，仅供调用方在本次请求内使用；调用方不得记录或返回给客户端
     */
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

    /**
     * 校验验证码。成功即消费（单次有效）。
     * 失败原因不区分，统一返回 false，由调用方给出不泄露账号信息的提示。
     */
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
        // 成功：单次有效
        invalidate(purpose, phone);
        return true;
    }

    private void invalidate(String purpose, String phone) {
        redis.delete(codeKey(purpose, phone));
        redis.delete(attemptsKey(purpose, phone));
    }

    /** SHA-256(用途:手机号:验证码)，十六进制。用途参与哈希，不同用途的同码不互相通用。 */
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
