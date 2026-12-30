package com.micro.platform.auth.ldap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.naming.AuthenticationException;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

/**
 * 基于 JNDI 的 LDAP/AD 认证，不引入 Spring Security。
 *
 * <p>两种模式：</p>
 * <ul>
 *   <li>直接绑定：配置 {@code user-dn-pattern}，用用户 DN + 密码 bind；</li>
 *   <li>搜索绑定：服务账号搜索用户 DN，再用用户 DN + 密码 bind。</li>
 * </ul>
 */
@Component
public class LdapAuthenticator {

    private static final Logger log = LoggerFactory.getLogger(LdapAuthenticator.class);
    private static final String LDAP_CTX_FACTORY = "com.sun.jndi.ldap.LdapCtxFactory";

    private final LdapAuthProperties properties;

    public LdapAuthenticator(LdapAuthProperties properties) {
        this.properties = properties;
    }

    public LdapAuthResult authenticate(String username, String password) {
        if (!properties.isEnabled()) {
            throw new LdapAuthenticationException(LdapAuthenticationException.Reason.CONFIGURATION, "LDAP 未启用");
        }
        String user = username == null ? "" : username.trim();
        if (user.isEmpty() || password == null || password.isEmpty()) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.INVALID_CREDENTIALS, "LDAP 凭据为空");
        }
        if (StringUtils.hasText(properties.getUserDnPattern())) {
            return authenticateDirect(user, password);
        }
        return authenticateBySearch(user, password);
    }

    private LdapAuthResult authenticateDirect(String username, String password) {
        String dn = properties.getUserDnPattern().replace("{0}", escapeDn(username));
        DirContext context = bindOrThrow(dn, password);
        try {
            LdapAuthResult enriched = enrichFromSearch(context, username, dn);
            return enriched != null ? enriched : new LdapAuthResult(username, username, null, dn, List.of());
        } finally {
            closeQuietly(context);
        }
    }

    private LdapAuthResult authenticateBySearch(String username, String password) {
        if (!StringUtils.hasText(properties.getBaseDn())
                || !StringUtils.hasText(properties.getUserSearchFilter())) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.CONFIGURATION, "LDAP 搜索模式缺少 base-dn/user-search-filter");
        }
        if (!properties.getUserSearchFilter().contains("{0}")) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.CONFIGURATION, "LDAP user-search-filter 必须包含 {0}");
        }

        SearchResult result;
        DirContext serviceContext = bindService();
        try {
            result = search(serviceContext, username);
        } finally {
            closeQuietly(serviceContext);
        }
        if (result == null) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.INVALID_CREDENTIALS, "LDAP 用户不存在");
        }

        String dn;
        try {
            dn = result.getNameInNamespace();
        } catch (UnsupportedOperationException e) {
            dn = result.getName() + "," + properties.getBaseDn();
        }
        DirContext userContext = bindOrThrow(dn, password);
        closeQuietly(userContext);
        return new LdapAuthResult(username, displayName(result.getAttributes(), username),
                email(result.getAttributes()), dn, groups(result.getAttributes()));
    }

    private DirContext bindService() {
        try {
            return bind(properties.getBindDn(), properties.getBindPassword());
        } catch (AuthenticationException e) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.CONFIGURATION, "LDAP 服务账号绑定失败", e);
        } catch (NamingException e) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.UNAVAILABLE, "LDAP 服务不可用", e);
        }
    }

    private DirContext bindOrThrow(String principal, String credentials) {
        try {
            return bind(principal, credentials);
        } catch (AuthenticationException e) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.INVALID_CREDENTIALS, "LDAP 用户名或密码错误", e);
        } catch (NamingException e) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.UNAVAILABLE, "LDAP 服务不可用", e);
        }
    }

    private DirContext bind(String principal, String credentials) throws NamingException {
        Hashtable<String, Object> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, LDAP_CTX_FACTORY);
        env.put(Context.PROVIDER_URL, properties.getUrl());
        env.put(Context.REFERRAL, "follow");
        env.put("com.sun.jndi.ldap.connect.timeout", String.valueOf(properties.getConnectTimeoutMs()));
        env.put("com.sun.jndi.ldap.read.timeout", String.valueOf(properties.getReadTimeoutMs()));

        if (StringUtils.hasText(principal)) {
            env.put(Context.SECURITY_AUTHENTICATION, "simple");
            env.put(Context.SECURITY_PRINCIPAL, principal);
            env.put(Context.SECURITY_CREDENTIALS, credentials == null ? "" : credentials);
        } else {
            env.put(Context.SECURITY_AUTHENTICATION, "none");
        }
        return new InitialDirContext(env);
    }

    private SearchResult search(DirContext context, String username) {
        String filter = properties.getUserSearchFilter().replace("{0}", escapeFilter(username));
        SearchControls controls = new SearchControls();
        controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
        controls.setReturningAttributes(new String[]{
                properties.getDisplayNameAttribute(), properties.getEmailAttribute(),
                properties.getMemberOfAttribute()});
        try {
            NamingEnumeration<SearchResult> results = context.search(properties.getBaseDn(), filter, controls);
            try {
                return results.hasMore() ? results.next() : null;
            } finally {
                results.close();
            }
        } catch (NamingException e) {
            throw new LdapAuthenticationException(
                    LdapAuthenticationException.Reason.UNAVAILABLE, "LDAP 搜索失败", e);
        }
    }

    private LdapAuthResult enrichFromSearch(DirContext context, String username, String dn) {
        if (!StringUtils.hasText(properties.getBaseDn())
                || !StringUtils.hasText(properties.getUserSearchFilter())
                || !properties.getUserSearchFilter().contains("{0}")) {
            return null;
        }
        try {
            SearchResult result = search(context, username);
            if (result == null) {
                return null;
            }
            return new LdapAuthResult(username, displayName(result.getAttributes(), username),
                    email(result.getAttributes()), dn, groups(result.getAttributes()));
        } catch (LdapAuthenticationException e) {
            log.debug("LDAP 属性补全失败，使用用户名兜底：{}", e.getMessage());
            return null;
        }
    }

    private String displayName(Attributes attributes, String fallback) {
        String value = attribute(attributes, properties.getDisplayNameAttribute());
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String email(Attributes attributes) {
        String value = attribute(attributes, properties.getEmailAttribute());
        return StringUtils.hasText(value) ? value : null;
    }

    private List<String> groups(Attributes attributes) {
        if (attributes == null || !StringUtils.hasText(properties.getMemberOfAttribute())) {
            return List.of();
        }
        try {
            Attribute attribute = attributes.get(properties.getMemberOfAttribute());
            if (attribute == null) {
                return List.of();
            }
            List<String> groups = new ArrayList<>();
            for (int i = 0; i < attribute.size(); i++) {
                Object value = attribute.get(i);
                if (value != null) {
                    groups.add(String.valueOf(value));
                }
            }
            return groups;
        } catch (NamingException e) {
            return List.of();
        }
    }

    private String attribute(Attributes attributes, String name) {
        if (attributes == null || !StringUtils.hasText(name)) {
            return null;
        }
        try {
            Attribute attribute = attributes.get(name);
            return attribute == null ? null : String.valueOf(attribute.get());
        } catch (NamingException e) {
            return null;
        }
    }

    private void closeQuietly(DirContext context) {
        if (context != null) {
            try {
                context.close();
            } catch (NamingException ignored) {
                // ignore close errors
            }
        }
    }

    /**
     * RFC 4515 过滤器转义，防止用户名注入搜索表达式。
     */
    static String escapeFilter(String value) {
        StringBuilder result = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> result.append("\\5c");
                case '*' -> result.append("\\2a");
                case '(' -> result.append("\\28");
                case ')' -> result.append("\\29");
                case '\0' -> result.append("\\00");
                default -> result.append(c);
            }
        }
        return result.toString();
    }

    /**
     * RFC 4514 DN 值转义，用于 user-dn-pattern 模式。
     */
    static String escapeDn(String value) {
        StringBuilder result = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean leadingOrTrailingSpace = c == ' ' && (i == 0 || i == value.length() - 1);
            if (c == '\\' || c == ',' || c == '+' || c == '"' || c == '<' || c == '>'
                    || c == ';' || c == '=' || (c == '#' && i == 0) || leadingOrTrailingSpace) {
                result.append('\\').append(c);
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
