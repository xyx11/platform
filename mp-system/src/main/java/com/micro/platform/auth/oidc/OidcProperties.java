package com.micro.platform.auth.oidc;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 通用 OIDC 登录配置。默认关闭。
 */
@Data
@Component
@ConfigurationProperties(prefix = "auth.oidc")
public class OidcProperties {

    private boolean enabled = false;

    /** IdP issuer，例如 https://idp.example.com/realms/platform。 */
    private String issuer = "";

    private String clientId = "";

    private String clientSecret = "";

    /** 后端回调地址，必须与 IdP 注册值完全一致。 */
    private String redirectUri = "";

    /** 前端回调地址，例如 https://platform.example.com/#/oidc-callback。 */
    private String frontendCallbackUrl = "/#/oidc-callback";

    private String scopes = "openid profile email";

    private String usernameClaim = "preferred_username";

    private String displayNameClaim = "name";

    private String emailClaim = "email";

    private boolean autoProvision = false;

    private String defaultRoleCode = "";

    private String providerName = "企业登录";

    private int timeoutSeconds = 10;
}
