package com.micro.platform.auth.mfa;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "auth.mfa")
public class MfaProperties {

    /** 全局开关；关闭时所有 MFA 接口返回未启用。 */
    private boolean enabled = true;

    /** otpauth URI 的 issuer。 */
    private String issuer = "Micro Platform";

    /** Base64 编码的 32 字节 AES 密钥；未配置时禁止 setup/enable。 */
    private String secretKey = "";

    private int digits = 6;

    private int period = 30;

    /** 允许前后多少个时间窗口。 */
    private int window = 1;

    /** MFA ticket 有效期（秒）。 */
    private int ticketTtlSeconds = 300;
}
