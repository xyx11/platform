package com.micro.platform.auth.oidc;

import com.fasterxml.jackson.databind.JsonNode;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ID Token 校验：RS256 签名、iss、aud、exp、nonce。
 */
@Component
public class OidcTokenVerifier {

    private static final long JWKS_CACHE_MILLIS = 10 * 60 * 1000L;

    private final OidcProperties properties;
    private final OidcHttpClient httpClient;
    private final OidcDiscoveryService discoveryService;

    private volatile Map<String, RSAKey> keys = Map.of();
    private volatile long keysAt;

    public OidcTokenVerifier(OidcProperties properties, OidcHttpClient httpClient,
                             OidcDiscoveryService discoveryService) {
        this.properties = properties;
        this.httpClient = httpClient;
        this.discoveryService = discoveryService;
    }

    public JWTClaimsSet verify(String idToken, String expectedNonce) {
        if (!StringUtils.hasText(idToken)) {
            throw invalid("缺少 id_token");
        }
        try {
            SignedJWT jwt = SignedJWT.parse(idToken);
            JWSAlgorithm algorithm = jwt.getHeader().getAlgorithm();
            if (algorithm == null || !algorithm.getName().startsWith("RS")) {
                throw invalid("不支持的 ID Token 算法");
            }
            RSAKey key = findKey(jwt.getHeader().getKeyID(), false);
            if (key == null) {
                key = findKey(jwt.getHeader().getKeyID(), true);
            }
            if (key == null) {
                throw invalid("找不到签名的 JWK");
            }
            JWSVerifier verifier = new RSASSAVerifier(key);
            if (!jwt.verify(verifier)) {
                throw invalid("ID Token 签名校验失败");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            validateClaims(claims, expectedNonce);
            return claims;
        } catch (OidcException e) {
            throw e;
        } catch (Exception e) {
            throw new OidcException(OidcException.Reason.INVALID_TOKEN, "ID Token 解析失败", e);
        }
    }

    private void validateClaims(JWTClaimsSet claims, String expectedNonce) {
        String issuer = normalize(properties.getIssuer());
        if (!issuer.equals(normalize(claims.getIssuer()))) {
            throw invalid("ID Token issuer 不匹配");
        }
        List<String> audience = claims.getAudience();
        if (audience == null || !audience.contains(properties.getClientId())) {
            throw invalid("ID Token audience 不匹配");
        }
        Date expiration = claims.getExpirationTime();
        if (expiration == null || expiration.toInstant().isBefore(Instant.now().minusSeconds(60))) {
            throw invalid("ID Token 已过期");
        }
        Date issuedAt = claims.getIssueTime();
        if (issuedAt != null && issuedAt.toInstant().isAfter(Instant.now().plusSeconds(60))) {
            throw invalid("ID Token 签发时间异常");
        }
        Object nonceClaim = claims.getClaim("nonce");
        String nonce = nonceClaim == null ? null : String.valueOf(nonceClaim);
        if (!StringUtils.hasText(expectedNonce) || !expectedNonce.equals(nonce)) {
            throw invalid("ID Token nonce 不匹配");
        }
    }

    private RSAKey findKey(String kid, boolean forceRefresh) {
        Map<String, RSAKey> current = keys;
        if (forceRefresh) {
            keysAt = 0;
        }
        if (forceRefresh || current.isEmpty() || System.currentTimeMillis() - keysAt > JWKS_CACHE_MILLIS) {
            current = loadKeys();
        }
        if (StringUtils.hasText(kid)) {
            return current.get(kid);
        }
        return current.values().stream().findFirst().orElse(null);
    }

    private synchronized Map<String, RSAKey> loadKeys() {
        if (!keys.isEmpty() && System.currentTimeMillis() - keysAt <= JWKS_CACHE_MILLIS) {
            return keys;
        }
        OidcProviderMetadata metadata = discoveryService.metadata();
        JsonNode json = httpClient.getJson(metadata.jwksUri());
        try {
            JWKSet set = JWKSet.parse(json.toString());
            Map<String, RSAKey> loaded = new HashMap<>();
            List<RSAKey> withoutKid = new ArrayList<>();
            for (JWK jwk : set.getKeys()) {
                if (jwk instanceof RSAKey rsaKey) {
                    if (StringUtils.hasText(rsaKey.getKeyID())) {
                        loaded.put(rsaKey.getKeyID(), rsaKey);
                    } else {
                        withoutKid.add(rsaKey);
                    }
                }
            }
            for (int i = 0; i < withoutKid.size(); i++) {
                loaded.put("__nokid_" + i, withoutKid.get(i));
            }
            keys = Map.copyOf(loaded);
            keysAt = System.currentTimeMillis();
            return keys;
        } catch (Exception e) {
            throw new OidcException(OidcException.Reason.UNAVAILABLE, "JWKS 解析失败", e);
        }
    }

    private OidcException invalid(String message) {
        return new OidcException(OidcException.Reason.INVALID_TOKEN, message);
    }

    private String normalize(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
