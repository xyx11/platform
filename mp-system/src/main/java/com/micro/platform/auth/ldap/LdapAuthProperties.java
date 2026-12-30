package com.micro.platform.auth.ldap;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * LDAP/AD 登录配置。默认关闭；开启后 AuthService 优先走 LDAP 认证。
 */
@Data
@Component
@ConfigurationProperties(prefix = "auth.ldap")
public class LdapAuthProperties {

    /** 是否启用 LDAP 认证。 */
    private boolean enabled = false;

    /** ldap://host:389 或 ldaps://host:636。 */
    private String url = "ldap://127.0.0.1:389";

    /** 用户搜索基准 DN，例如 ou=people,dc=example,dc=com。 */
    private String baseDn = "";

    /** 搜索过滤器，必须包含 {0}，例如 (uid={0}) 或 (sAMAccountName={0})。 */
    private String userSearchFilter = "(uid={0})";

    /** 直接绑定模式：例如 uid={0},ou=people,dc=example,dc=com；为空则使用搜索模式。 */
    private String userDnPattern = "";

    /** 搜索模式使用的服务账号 DN；为空则匿名搜索。 */
    private String bindDn = "";

    private String bindPassword = "";

    private String displayNameAttribute = "cn";

    private String emailAttribute = "mail";

    /** 用户组属性；AD 常见为 memberOf，其他目录可配置为 businessCategory 等。 */
    private String memberOfAttribute = "memberOf";

    /** 组 DN → 角色编码映射，格式：groupDn=roleCode;groupDn=roleCode。 */
    private String groupRoleMap = "";

    /** 本地不存在用户时是否自动开户。 */
    private boolean autoProvision = false;

    /** 自动开户使用的角色编码，例如 technician。 */
    private String defaultRoleCode = "";

    /** LDAP 不可用/密码错误时是否允许回退到本地密码（用于 admin 应急）。 */
    private boolean localFallback = true;

    private int connectTimeoutMs = 5000;

    private int readTimeoutMs = 5000;
}
