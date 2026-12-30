package com.micro.platform.auth.oidc;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;

/**
 * OIDC 发现文档缓存。默认缓存 10 分钟，避免每次登录都请求 IdP。
 */
@Component
public class OidcDiscoveryService {

    private static final long CACHE_MILLIS = 10 * 60 * 1000L;

    private final OidcProperties properties;
    private final OidcHttpClient httpClient;

    private volatile OidcProviderMetadata cached;
    private volatile long cachedAt;

    public OidcDiscoveryService(OidcProperties properties, OidcHttpClient httpClient) {
        this.properties = properties;
        this.httpClient = httpClient;
    }

    public OidcProviderMetadata metadata() {
        if (!properties.isEnabled()) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC 未启用");
        }
        if (!StringUtils.hasText(properties.getIssuer())) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC issuer 未配置");
        }
        OidcProviderMetadata current = cached;
        if (current != null && System.currentTimeMillis() - cachedAt < CACHE_MILLIS) {
            return current;
        }
        synchronized (this) {
            if (cached != null && System.currentTimeMillis() - cachedAt < CACHE_MILLIS) {
                return cached;
            }
            String issuer = normalize(properties.getIssuer());
            String url = issuer + "/.well-known/openid-configuration";
            JsonNode json = httpClient.getJson(url);
            String actualIssuer = text(json, "issuer");
            if (!issuer.equals(normalize(actualIssuer))) {
                throw new OidcException(OidcException.Reason.CONFIGURATION,
                        "OIDC issuer 不匹配：期望 " + issuer + "，实际 " + actualIssuer);
            }
            OidcProviderMetadata metadata = new OidcProviderMetadata(
                    actualIssuer,
                    required(json, "authorization_endpoint"),
                    required(json, "token_endpoint"),
                    required(json, "jwks_uri"));
            cached = metadata;
            cachedAt = System.currentTimeMillis();
            return metadata;
        }
    }

    public void refresh() {
        cached = null;
        cachedAt = 0;
    }

    public long cacheAgeMillis() {
        return cached == null ? -1 : Instant.now().toEpochMilli() - cachedAt;
    }

    private String required(JsonNode json, String field) {
        String value = text(json, field);
        if (!StringUtils.hasText(value)) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC 发现文档缺少 " + field);
        }
        return value;
    }

    private String text(JsonNode json, String field) {
        JsonNode node = json == null ? null : json.get(field);
        return node == null || node.isNull() ? null : node.asText();
    }

    private String normalize(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
