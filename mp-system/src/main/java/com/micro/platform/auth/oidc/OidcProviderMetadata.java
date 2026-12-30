package com.micro.platform.auth.oidc;

/**
 * OIDC 发现文档中的必要端点。
 */
public record OidcProviderMetadata(String issuer, String authorizationEndpoint,
                                   String tokenEndpoint, String jwksUri) {
}
