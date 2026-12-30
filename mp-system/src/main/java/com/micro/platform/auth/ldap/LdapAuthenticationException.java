package com.micro.platform.auth.ldap;

/**
 * LDAP 认证失败原因。对外只暴露经过归类的提示，避免泄露目录结构。
 */
public class LdapAuthenticationException extends RuntimeException {

    public enum Reason {
        INVALID_CREDENTIALS,
        UNAVAILABLE,
        CONFIGURATION
    }

    private final Reason reason;

    public LdapAuthenticationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public LdapAuthenticationException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
