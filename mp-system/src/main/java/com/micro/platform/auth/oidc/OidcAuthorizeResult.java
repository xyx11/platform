package com.micro.platform.auth.oidc;

/**
 * 授权地址 + state，前端据此跳转 IdP。
 */
public record OidcAuthorizeResult(String authorizationUrl, String state) {
}
