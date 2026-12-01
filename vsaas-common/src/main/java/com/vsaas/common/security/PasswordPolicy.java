package com.vsaas.common.security;

import com.vsaas.common.core.BusinessException;

import java.util.Set;

public final class PasswordPolicy {
    private static final Set<String> COMMON = Set.of("admin123", "password", "12345678", "123456789", "qwerty123");

    private PasswordPolicy() {}

    /** 至少 10 位，同时包含字母和数字，且不在常见弱口令内 */
    public static void check(String pwd) {
        if (pwd == null || pwd.length() < 10 || pwd.length() > 72) {
            throw new BusinessException(400, "密码长度需为 10-72 位");
        }
        boolean letter = pwd.chars().anyMatch(Character::isLetter);
        boolean digit = pwd.chars().anyMatch(Character::isDigit);
        if (!letter || !digit || COMMON.contains(pwd.toLowerCase())) {
            throw new BusinessException(400, "密码需同时包含字母和数字，且不能是常见弱口令");
        }
    }
}
