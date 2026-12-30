package com.micro.platform.system.license;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "license")
public class LicenseProperties {

    /** 是否启用离线 License 校验。 */
    private boolean enabled = false;

    /**
     * 是否强制执行授权（默认只记录状态）。
     *
     * <p>开启后，无效/过期的 License 会阻止应用启动，并拒绝业务接口及后台定时任务。</p>
     */
    private boolean enforce = false;

    /** License 文件路径，例如 /opt/micro-platform/conf/license.json。 */
    private String file = "";

    /** Base64(DER) RSA 公钥。 */
    private String publicKey = "";

    /**
     * 记录最后一次观测到的系统时间，用于检测时钟回拨。
     *
     * <p>留空时默认使用 License 文件同目录的 {@code <文件名>.last-seen}。</p>
     */
    private String stateFile = "";

    /** 允许的时钟回拨容差（秒），用于兼容 NTP 小幅校时；默认 120 秒。 */
    private long clockRollbackToleranceSeconds = 120;
}
