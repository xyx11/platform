package com.micro.platform.auth.mfa;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.mapper.SysUserMfaMapper;
import com.micro.platform.system.mapper.SysUserMfaRecoveryMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MfaService {

    private static final String RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int RECOVERY_CODE_COUNT = 8;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final BCryptPasswordEncoder RECOVERY_ENCODER = new BCryptPasswordEncoder();

    private final MfaProperties properties;
    private final SysUserMfaMapper mfaMapper;
    private final SysUserMfaRecoveryMapper recoveryMapper;
    private final MfaCrypto crypto;

    public MfaService(MfaProperties properties, SysUserMfaMapper mfaMapper,
                      SysUserMfaRecoveryMapper recoveryMapper, MfaCrypto crypto) {
        this.properties = properties;
        this.mfaMapper = mfaMapper;
        this.recoveryMapper = recoveryMapper;
        this.crypto = crypto;
    }

    public boolean isEnabled(Long userId) {
        if (!properties.isEnabled() || userId == null) {
            return false;
        }
        SysUserMfa mfa = mfaMapper.selectById(userId);
        return mfa != null && mfa.getEnabled() != null && mfa.getEnabled() == 1;
    }

    public MfaStatus status(Long userId) {
        SysUserMfa mfa = mfaMapper.selectById(userId);
        return new MfaStatus(mfa != null && mfa.getEnabled() != null && mfa.getEnabled() == 1,
                mfa != null);
    }

    public MfaSetup setup(Long userId, String username) {
        if (!properties.isEnabled()) {
            throw new BusinessException(400, "MFA 未启用");
        }
        if (!crypto.available()) {
            throw new BusinessException(503, "MFA 未配置加密密钥，请联系管理员");
        }
        SysUserMfa existing = mfaMapper.selectById(userId);
        if (existing != null && existing.getEnabled() != null && existing.getEnabled() == 1) {
            throw new BusinessException(400, "MFA 已启用，请先关闭");
        }
        String secret = Totp.generateSecret();
        LocalDateTime now = LocalDateTime.now();
        SysUserMfa mfa = existing == null ? new SysUserMfa() : existing;
        mfa.setUserId(userId);
        mfa.setSecret(crypto.encrypt(secret));
        mfa.setEnabled(0);
        mfa.setCreateTime(existing == null ? now : existing.getCreateTime());
        mfa.setUpdateTime(now);
        if (existing == null) {
            mfaMapper.insert(mfa);
        } else {
            mfaMapper.updateById(mfa);
        }
        String account = StringUtils.hasText(username) ? username : String.valueOf(userId);
        return new MfaSetup(secret, Totp.otpauthUri(properties.getIssuer(), account, secret,
                properties.getDigits(), properties.getPeriod()));
    }

    @Transactional(rollbackFor = Exception.class)
    public List<String> enable(Long userId, String code) {
        SysUserMfa mfa = requireRow(userId);
        if (mfa.getEnabled() != null && mfa.getEnabled() == 1) {
            throw new BusinessException(400, "MFA 已启用");
        }
        String secret = crypto.decrypt(mfa.getSecret());
        if (!verifyCode(secret, code)) {
            throw new BusinessException(400, "验证码错误");
        }
        mfa.setEnabled(1);
        mfa.setUpdateTime(LocalDateTime.now());
        mfaMapper.updateById(mfa);
        return replaceRecoveryCodes(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    public List<String> regenerateRecoveryCodes(Long userId, String code) {
        SysUserMfa mfa = requireRow(userId);
        if (mfa.getEnabled() == null || mfa.getEnabled() != 1) {
            throw new BusinessException(400, "MFA 未启用");
        }
        if (!verifyCode(crypto.decrypt(mfa.getSecret()), code)) {
            throw new BusinessException(400, "验证码错误");
        }
        return replaceRecoveryCodes(userId);
    }

    public void disable(Long userId, String code) {
        SysUserMfa mfa = requireRow(userId);
        if (mfa.getEnabled() == null || mfa.getEnabled() != 1) {
            throw new BusinessException(400, "MFA 未启用");
        }
        if (!verifyCode(crypto.decrypt(mfa.getSecret()), code)) {
            throw new BusinessException(400, "验证码错误");
        }
        mfaMapper.deleteById(userId);
        recoveryMapper.delete(new LambdaQueryWrapper<SysUserMfaRecovery>()
                .eq(SysUserMfaRecovery::getUserId, userId));
    }

    public boolean verify(Long userId, String code) {
        if (!properties.isEnabled()) {
            return true;
        }
        SysUserMfa mfa = mfaMapper.selectById(userId);
        if (mfa == null || mfa.getEnabled() == null || mfa.getEnabled() != 1) {
            return true;
        }
        if (!StringUtils.hasText(code)) {
            return false;
        }
        if (verifyCode(crypto.decrypt(mfa.getSecret()), code)) {
            return true;
        }
        return verifyRecoveryCode(userId, code);
    }

    public void reset(Long userId) {
        mfaMapper.deleteById(userId);
        recoveryMapper.delete(new LambdaQueryWrapper<SysUserMfaRecovery>()
                .eq(SysUserMfaRecovery::getUserId, userId));
    }

    private SysUserMfa requireRow(Long userId) {
        SysUserMfa mfa = mfaMapper.selectById(userId);
        if (mfa == null) {
            throw new BusinessException(400, "MFA 未初始化");
        }
        return mfa;
    }

    private boolean verifyCode(String secret, String code) {
        return Totp.verify(secret, code, Instant.now(), properties.getDigits(),
                properties.getPeriod(), properties.getWindow());
    }

    private boolean verifyRecoveryCode(Long userId, String code) {
        String normalized = code.replace("-", "").replace(" ", "").toUpperCase();
        if (normalized.length() < 8) {
            return false;
        }
        List<SysUserMfaRecovery> codes = recoveryMapper.selectList(
                new LambdaQueryWrapper<SysUserMfaRecovery>()
                        .eq(SysUserMfaRecovery::getUserId, userId)
                        .eq(SysUserMfaRecovery::getUsed, 0));
        for (SysUserMfaRecovery recovery : codes) {
            if (RECOVERY_ENCODER.matches(normalized, recovery.getCodeHash())) {
                recovery.setUsed(1);
                recovery.setUsedTime(LocalDateTime.now());
                recoveryMapper.updateById(recovery);
                return true;
            }
        }
        return false;
    }

    private List<String> replaceRecoveryCodes(Long userId) {
        recoveryMapper.delete(new LambdaQueryWrapper<SysUserMfaRecovery>()
                .eq(SysUserMfaRecovery::getUserId, userId));
        List<String> codes = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String plain = generateRecoveryCode();
            SysUserMfaRecovery recovery = new SysUserMfaRecovery();
            recovery.setUserId(userId);
            recovery.setCodeHash(RECOVERY_ENCODER.encode(plain.replace("-", "")));
            recovery.setUsed(0);
            recovery.setCreateTime(now);
            recoveryMapper.insert(recovery);
            codes.add(plain);
        }
        return codes;
    }

    private String generateRecoveryCode() {
        StringBuilder result = new StringBuilder(11);
        for (int i = 0; i < 10; i++) {
            if (i == 5) {
                result.append('-');
            }
            result.append(RECOVERY_ALPHABET.charAt(RANDOM.nextInt(RECOVERY_ALPHABET.length())));
        }
        return result.toString();
    }
}
