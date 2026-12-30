package com.micro.platform.auth.mfa;

import com.micro.platform.common.core.exception.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * MFA secret 的 AES-GCM 加密。密钥由 AUTH_MFA_SECRET_KEY 提供（Base64 32 字节）。
 */
@Component
public class MfaCrypto {

    private static final String PREFIX = "v1:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec key;

    public MfaCrypto(MfaProperties properties) {
        String raw = properties.getSecretKey();
        if (!StringUtils.hasText(raw)) {
            this.key = null;
            return;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(raw.trim());
            if (bytes.length != 16 && bytes.length != 24 && bytes.length != 32) {
                throw new IllegalArgumentException("AES 密钥长度必须为 16/24/32 字节");
            }
            this.key = new SecretKeySpec(bytes, "AES");
        } catch (Exception e) {
            throw new IllegalStateException("AUTH_MFA_SECRET_KEY 不是合法的 Base64 AES 密钥", e);
        }
    }

    public boolean available() {
        return key != null;
    }

    public String encrypt(String plaintext) {
        requireAvailable();
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new BusinessException("MFA 密钥加密失败");
        }
    }

    public String decrypt(String ciphertext) {
        requireAvailable();
        if (ciphertext == null || !ciphertext.startsWith(PREFIX)) {
            throw new BusinessException("MFA 密钥格式错误");
        }
        try {
            byte[] combined = Base64.getDecoder().decode(ciphertext.substring(PREFIX.length()));
            byte[] iv = new byte[12];
            byte[] encrypted = new byte[combined.length - 12];
            System.arraycopy(combined, 0, iv, 0, 12);
            System.arraycopy(combined, 12, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new BusinessException("MFA 密钥解密失败");
        }
    }

    private void requireAvailable() {
        if (key == null) {
            throw new BusinessException(503, "MFA 未配置加密密钥，请联系管理员");
        }
    }
}
