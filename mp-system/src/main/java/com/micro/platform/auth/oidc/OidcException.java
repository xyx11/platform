package com.micro.platform.auth.oidc;

/**
 * OIDC 流程异常，对外统一转成业务错误。
 */
public class OidcException extends RuntimeException {

    public enum Reason {
        INVALID_STATE,
        INVALID_TOKEN,
        UNAVAILABLE,
        CONFIGURATION,
        USER_NOT_PROVISIONED
    }

    private final Reason reason;

    public OidcException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public OidcException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
