package com.micro.platform.auth.security;

import com.micro.platform.common.core.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 密码复杂度策略。用于创建用户、重置密码、修改密码。
 */
@Component
public class PasswordPolicy {

    private static final Pattern UPPER = Pattern.compile("[A-Z]");
    private static final Pattern LOWER = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[^A-Za-z0-9]");

    private final AuthSecurityProperties properties;

    public PasswordPolicy(AuthSecurityProperties properties) {
        this.properties = properties;
    }

    public boolean isExpired(java.time.LocalDateTime passwordUpdateTime) {
        int days = properties.getPasswordExpireDays();
        if (days <= 0 || passwordUpdateTime == null) {
            return false;
        }
        return passwordUpdateTime.plusDays(days).isBefore(java.time.LocalDateTime.now());
    }

    public void validate(String password) {
        if (password == null || password.isEmpty()) {
            throw new BusinessException(400, "密码不能为空");
        }
        if (password.length() < properties.getPasswordMinLength()) {
            throw new BusinessException(400,
                    "密码长度不能少于 " + properties.getPasswordMinLength() + " 位");
        }
        if (password.length() > properties.getPasswordMaxLength()) {
            throw new BusinessException(400,
                    "密码长度不能超过 " + properties.getPasswordMaxLength() + " 位");
        }
        if (properties.isRequireUpper() && !UPPER.matcher(password).find()) {
            throw new BusinessException(400, "密码必须包含大写字母");
        }
        if (properties.isRequireLower() && !LOWER.matcher(password).find()) {
            throw new BusinessException(400, "密码必须包含小写字母");
        }
        if (properties.isRequireDigit() && !DIGIT.matcher(password).find()) {
            throw new BusinessException(400, "密码必须包含数字");
        }
        if (properties.isRequireSpecial() && !SPECIAL.matcher(password).find()) {
            throw new BusinessException(400, "密码必须包含特殊字符");
        }
    }
}
