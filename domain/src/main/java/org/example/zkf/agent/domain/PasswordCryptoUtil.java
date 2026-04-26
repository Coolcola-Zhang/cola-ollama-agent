package org.example.zkf.agent.domain;

import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 密码加密解密工具类
 * 使用AES-256-GCM加密算法，提供安全的密码加密和解密功能
 */
@Component
public class PasswordCryptoUtil {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12; // GCM推荐的IV长度
    private static final int GCM_TAG_LENGTH = 128; // GCM认证标签长度

    private final SecretKey secretKey;

    /**
     * 构造函数 - 自动生成密钥
     */
    public PasswordCryptoUtil() {
        this.secretKey = generateKey();
    }

    /**
     * 构造函数 - 使用指定的密钥字符串
     *
     * @param keyString 密钥字符串（Base64编码）
     */
    public PasswordCryptoUtil(String keyString) {
        byte[] decodedKey = Base64.getDecoder().decode(keyString);
        this.secretKey = new SecretKeySpec(decodedKey, 0, decodedKey.length, ALGORITHM);
    }

    /**
     * 生成AES密钥
     *
     * @return SecretKey
     */
    private SecretKey generateKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM);
            keyGenerator.init(KEY_SIZE, new SecureRandom());
            return keyGenerator.generateKey();
        } catch (Exception e) {
            throw new RuntimeException("生成密钥失败", e);
        }
    }

    /**
     * 获取Base64编码的密钥字符串（用于保存和复用）
     *
     * @return Base64编码的密钥
     */
    public String getKeyString() {
        return Base64.getEncoder().encodeToString(secretKey.getEncoded());
    }

    /**
     * 加密密码
     *
     * @param password 明文密码
     * @return 加密后的密码（格式：IV:加密数据，均为Base64编码）
     */
    public String encrypt(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }

        try {
            // 生成随机IV
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);

            // 初始化加密器
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

            // 执行加密
            byte[] encryptedBytes = cipher.doFinal(password.getBytes("UTF-8"));

            // 将IV和加密数据组合并Base64编码
            byte[] combined = new byte[iv.length + encryptedBytes.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encryptedBytes, 0, combined, iv.length, encryptedBytes.length);

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("加密失败", e);
        }
    }

    /**
     * 解密密码
     *
     * @param encryptedPassword 加密后的密码（格式：IV:加密数据，均为Base64编码）
     * @return 明文密码
     */
    public String decrypt(String encryptedPassword) {
        if (encryptedPassword == null || encryptedPassword.isEmpty()) {
            throw new IllegalArgumentException("加密密码不能为空");
        }

        try {
            // Base64解码
            byte[] combined = Base64.getDecoder().decode(encryptedPassword);

            // 提取IV和加密数据
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] encryptedBytes = new byte[combined.length - GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(combined, GCM_IV_LENGTH, encryptedBytes, 0, encryptedBytes.length);

            // 初始化解密器
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

            // 执行解密
            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

            return new String(decryptedBytes, "UTF-8");
        } catch (Exception e) {
            throw new RuntimeException("解密失败，可能是密钥不匹配或数据被篡改", e);
        }
    }

    /**
     * 验证密码是否正确
     *
     * @param rawPassword     明文密码
     * @param encryptedPassword 加密后的密码
     * @return 是否匹配
     */
    public boolean verify(String rawPassword, String encryptedPassword) {
        try {
            String decryptedPassword = decrypt(encryptedPassword);
            return rawPassword.equals(decryptedPassword);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 测试方法
     */
    public static void main(String[] args) {
        System.out.println("=== 密码加密解密工具测试 ===\n");

        // 创建工具实例
        PasswordCryptoUtil cryptoUtil = new PasswordCryptoUtil();

        // 打印密钥（实际使用时应该安全保存）
        String keyString = cryptoUtil.getKeyString();
        System.out.println("生成的密钥（Base64）: " + keyString);
        System.out.println();

        // 测试密码
        String originalPassword = "MySecure@Password123";
        System.out.println("原始密码: " + originalPassword);

        // 加密
        String encrypted = cryptoUtil.encrypt(originalPassword);
        System.out.println("加密后: " + encrypted);
        System.out.println();

        // 解密
        String decrypted = cryptoUtil.decrypt(encrypted);
        System.out.println("解密后: " + decrypted);
        System.out.println();

        // 验证
        boolean isMatch = cryptoUtil.verify(originalPassword, encrypted);
        System.out.println("密码验证结果: " + (isMatch ? "匹配 ✓" : "不匹配 ✗"));
        System.out.println();

        // 测试错误密码
        String wrongPassword = "WrongPassword";
        boolean isWrongMatch = cryptoUtil.verify(wrongPassword, encrypted);
        System.out.println("错误密码验证结果: " + (isWrongMatch ? "匹配 ✓" : "不匹配 ✗"));
        System.out.println();

        // 测试使用相同密钥创建新实例
        System.out.println("--- 测试密钥复用 ---");
        PasswordCryptoUtil anotherUtil = new PasswordCryptoUtil(keyString);
        String decryptedByAnother = anotherUtil.decrypt(encrypted);
        System.out.println("使用相同密钥解密: " + decryptedByAnother);
        System.out.println("跨实例验证: " + (originalPassword.equals(decryptedByAnother) ? "成功 ✓" : "失败 ✗"));
        System.out.println();

        // 测试多个密码加密
        System.out.println("--- 测试多个密码 ---");
        String[] passwords = {"password1", "复杂密码@123", "Admin#2024!"};
        for (String pwd : passwords) {
            String enc = cryptoUtil.encrypt(pwd);
            String dec = cryptoUtil.decrypt(enc);
            System.out.printf("原始: %-20s -> 加密: %-40s -> 解密: %-20s [%s]\n",
                    pwd, enc.substring(0, Math.min(40, enc.length())) + "...", dec,
                    pwd.equals(dec) ? "✓" : "✗");
        }
    }
}
