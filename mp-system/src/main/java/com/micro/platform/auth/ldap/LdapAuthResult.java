package com.micro.platform.auth.ldap;

import java.util.List;

/**
 * LDAP 认证结果，仅包含登录所需的展示属性，不返回密码或完整目录。
 */
public record LdapAuthResult(String username, String displayName, String email, String dn,
                             List<String> groups) {

    public LdapAuthResult {
        groups = groups == null ? List.of() : List.copyOf(groups);
    }

    public LdapAuthResult(String username, String displayName, String email, String dn) {
        this(username, displayName, email, dn, List.of());
    }
}
