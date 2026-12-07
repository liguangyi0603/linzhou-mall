package com.linzhou.mall.common.util;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * 密码工具：MD5 摘要（课程设计使用，生产建议 BCrypt）
 */
public class PasswordUtil {

    public static String encrypt(String raw) {
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean matches(String raw, String encrypted) {
        return encrypt(raw).equalsIgnoreCase(encrypted);
    }
}