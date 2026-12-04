package com.vsaas.common.security;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * 关键密钥的统一强度校验。JWT、签名令牌、服务间调用、媒体钩子密钥都走这里，
 * 避免每个服务各写一套规则而漏判。
 *
 * 校验规则：
 * 1) 必须显式配置；
 * 2) UTF-8 字节数不得低于下限；
 * 3) 不得命中仓库中出现过的占位/示例密钥（一旦进过 Git 就视为已泄露）；
 * 4) 不得以明显的占位前缀开头，或包含 change-me 之类字样。
 */
public final class SecretGuard {

    /** 仓库历史版本、示例文件与 dev compose 中出现过的占位密钥，一律视为已泄露 */
    private static final Set<String> BURNED = Set.of(
            "vsaas-jwt-secret-key-2026-please-change-it-to-very-long-string-at-least-32-bytes",
            "change-me-long-random",
            "dev-only-internal-secret-0123456789abcd",
            "dev-hook-secret-change-me",
            "vsaas-hook-secret-change-me");

    private static final Set<String> WEAK_PREFIXES = Set.of(
            "change-me", "changeme", "dev-", "dev_", "test-", "example", "your-", "please-change", "vsaas-dev");

    private static final Set<String> WEAK_SUBSTRINGS = Set.of("change-me", "changeme", "please-change");

    private SecretGuard() {
    }

    public static boolean isWeak(String value) {
        if (value == null || value.isBlank()) {
            return true;
        }
        if (BURNED.contains(value)) {
            return true;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        for (String p : WEAK_PREFIXES) {
            if (lower.startsWith(p)) {
                return true;
            }
        }
        for (String s : WEAK_SUBSTRINGS) {
            if (lower.contains(s)) {
                return true;
            }
        }
        return false;
    }

    /** 校验失败直接抛 IllegalStateException，使服务拒绝启动（fail-closed） */
    public static void require(String name, String value, int minBytes) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("未配置 " + name + "，拒绝启动");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length < minBytes) {
            throw new IllegalStateException(name + " 至少需要 " + minBytes + " 字节，拒绝启动");
        }
        if (isWeak(value)) {
            throw new IllegalStateException(name + " 使用了仓库中出现过的占位/示例密钥，"
                    + "请用 scripts/gen-env.sh 重新生成随机密钥");
        }
    }
}
