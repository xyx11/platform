package com.micro.platform.auth.dto;

import java.io.Serializable;

/**
 * 登录响应 DTO
 */
public class LoginResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 访问令牌
     */
    private String accessToken;

    /**
     * 刷新令牌（长期，仅用于换取新 accessToken）
     */
    private String refreshToken;

    /**
     * 令牌类型
     */
    private String tokenType;

    /**
     * 过期时间（秒）
     */
    private Long expiresIn;

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 认证来源：local / ldap / local-fallback / oidc / mfa
     */
    private String authSource;

    /**
     * 是否需要 MFA 二次验证；为 true 时 mfaTicket 非空，不返回 token。
     */
    private Boolean mfaRequired;

    private String mfaTicket;

    /**
     * 密码已过期，需要先修改；passwordTicket 非空。
     */
    private Boolean passwordExpired;

    private String passwordTicket;

    public LoginResponse() {
    }

    private LoginResponse(Builder builder) {
        this.accessToken = builder.accessToken;
        this.refreshToken = builder.refreshToken;
        this.tokenType = builder.tokenType;
        this.expiresIn = builder.expiresIn;
        this.userId = builder.userId;
        this.username = builder.username;
        this.nickname = builder.nickname;
        this.avatar = builder.avatar;
        this.authSource = builder.authSource;
        this.mfaRequired = builder.mfaRequired;
        this.mfaTicket = builder.mfaTicket;
        this.passwordExpired = builder.passwordExpired;
        this.passwordTicket = builder.passwordTicket;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public Long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(Long expiresIn) {
        this.expiresIn = expiresIn;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getAuthSource() {
        return authSource;
    }

    public void setAuthSource(String authSource) {
        this.authSource = authSource;
    }

    public Boolean getMfaRequired() {
        return mfaRequired;
    }

    public void setMfaRequired(Boolean mfaRequired) {
        this.mfaRequired = mfaRequired;
    }

    public String getMfaTicket() {
        return mfaTicket;
    }

    public void setMfaTicket(String mfaTicket) {
        this.mfaTicket = mfaTicket;
    }

    public Boolean getPasswordExpired() {
        return passwordExpired;
    }

    public void setPasswordExpired(Boolean passwordExpired) {
        this.passwordExpired = passwordExpired;
    }

    public String getPasswordTicket() {
        return passwordTicket;
    }

    public void setPasswordTicket(String passwordTicket) {
        this.passwordTicket = passwordTicket;
    }

    public static class Builder {
        private String accessToken;
        private String refreshToken;
        private String tokenType;
        private Long expiresIn;
        private Long userId;
        private String username;
        private String nickname;
        private String avatar;
        private String authSource;
        private Boolean mfaRequired;
        private String mfaTicket;
        private Boolean passwordExpired;
        private String passwordTicket;

        public Builder accessToken(String accessToken) {
            this.accessToken = accessToken;
            return this;
        }

        public Builder refreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
            return this;
        }

        public Builder tokenType(String tokenType) {
            this.tokenType = tokenType;
            return this;
        }

        public Builder expiresIn(Long expiresIn) {
            this.expiresIn = expiresIn;
            return this;
        }

        public Builder userId(Long userId) {
            this.userId = userId;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder nickname(String nickname) {
            this.nickname = nickname;
            return this;
        }

        public Builder avatar(String avatar) {
            this.avatar = avatar;
            return this;
        }

        public Builder authSource(String authSource) {
            this.authSource = authSource;
            return this;
        }

        public Builder mfaRequired(Boolean mfaRequired) {
            this.mfaRequired = mfaRequired;
            return this;
        }

        public Builder mfaTicket(String mfaTicket) {
            this.mfaTicket = mfaTicket;
            return this;
        }

        public Builder passwordExpired(Boolean passwordExpired) {
            this.passwordExpired = passwordExpired;
            return this;
        }

        public Builder passwordTicket(String passwordTicket) {
            this.passwordTicket = passwordTicket;
            return this;
        }

        public LoginResponse build() {
            return new LoginResponse(this);
        }
    }
}