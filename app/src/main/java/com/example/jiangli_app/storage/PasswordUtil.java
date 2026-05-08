package com.example.jiangli_app.storage;

import android.util.Base64;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 密码安全工具：PBKDF2WithHmacSHA512 哈希 + 随机盐
 */
public class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA512";
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    /** 生成随机盐（Base64 编码） */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    /** 对密码进行哈希 */
    public static String hash(String password, String salt) {
        try {
            byte[] saltBytes = Base64.decode(salt, Base64.NO_WRAP);
            KeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes,
                    ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("Password hashing failed", e);
        }
    }

    /** 验证密码 */
    public static boolean verify(String password, String salt, String expectedHash) {
        String actualHash = hash(password, salt);
        return actualHash.equals(expectedHash);
    }

    /** 判断字符串是否已是哈希+salt格式（格式：salt$hash） */
    public static boolean isHashed(String stored) {
        return stored != null && stored.contains("$") && stored.split("\\$").length == 2;
    }

    /** 从存储格式中提取盐值 */
    public static String extractSalt(String stored) {
        if (isHashed(stored)) {
            return stored.split("\\$")[0];
        }
        return null;
    }

    /** 从存储格式中提取哈希值 */
    public static String extractHash(String stored) {
        if (isHashed(stored)) {
            return stored.split("\\$")[1];
        }
        return null;
    }

    /** 组合盐和哈希为存储格式 */
    public static String combine(String salt, String hash) {
        return salt + "$" + hash;
    }
}
