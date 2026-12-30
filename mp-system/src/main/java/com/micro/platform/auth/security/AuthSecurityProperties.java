package com.micro.platform.auth.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 登录安全与密码策略配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "auth.security")
public class AuthSecurityProperties {

    /** 是否启用登录失败锁定。 */
    private boolean enabled = true;

    /** 同一用户名+IP 在窗口内允许的失败次数。 */
    private int maxFailures = 5;

    /** 达到上限后的锁定时长（分钟）。 */
    private int lockMinutes = 15;

    /** 失败计数窗口（分钟）。 */
    private int failureWindowMinutes = 15;

    private int passwordMinLength = 8;

    /** BCrypt 只使用前 72 字节，超过部分无效，因此限制上限。 */
    private int passwordMaxLength = 72;

    private boolean requireUpper = true;

    private boolean requireLower = true;

    private boolean requireDigit = true;

    private boolean requireSpecial = false;

    /** 密码有效期（天）；0 表示不过期。 */
    private int passwordExpireDays = 0;

    /** 禁止复用的历史密码数量。 */
    private int passwordHistoryCount = 5;
}
