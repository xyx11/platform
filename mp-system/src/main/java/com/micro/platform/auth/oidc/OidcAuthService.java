package com.micro.platform.auth.oidc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.auth.service.AuthService;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.redis.util.RedisUtil;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysRoleMapper;
import com.micro.platform.system.mapper.SysUserMapper;
import com.nimbusds.jwt.JWTClaimsSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * OIDC 授权码 + PKCE 流程。ID Token 校验通过后签发一次性登录码，前端再换取 Sa-Token。
 */
@Service
public class OidcAuthService {

    private static final Logger log = LoggerFactory.getLogger(OidcAuthService.class);
    private static final String STATE_PREFIX = "auth:oidc:state:";
    private static final String CODE_PREFIX = "auth:oidc:code:";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final OidcProperties properties;
    private final OidcDiscoveryService discoveryService;
    private final OidcHttpClient httpClient;
    private final OidcTokenVerifier tokenVerifier;
    private final RedisUtil redisUtil;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final AuthService authService;

    public OidcAuthService(OidcProperties properties, OidcDiscoveryService discoveryService,
                           OidcHttpClient httpClient, OidcTokenVerifier tokenVerifier,
                           RedisUtil redisUtil, SysUserMapper userMapper, SysRoleMapper roleMapper,
                           AuthService authService) {
        this.properties = properties;
        this.discoveryService = discoveryService;
        this.httpClient = httpClient;
        this.tokenVerifier = tokenVerifier;
        this.redisUtil = redisUtil;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.authService = authService;
    }

    public boolean isEnabled() {
        return properties.isEnabled();
    }

    public String providerName() {
        return properties.getProviderName();
    }

    public Map<String, Object> config() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("enabled", properties.isEnabled());
        config.put("providerName", properties.getProviderName());
        return config;
    }

    public OidcAuthorizeResult authorize() {
        OidcProviderMetadata metadata = discoveryService.metadata();
        String state = randomToken(32);
        String nonce = randomToken(32);
        String verifier = randomToken(48);
        String challenge = base64Url(sha256(verifier));
        String redirectUri = properties.getRedirectUri();
        if (!StringUtils.hasText(redirectUri)) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC redirect-uri 未配置");
        }

        Map<String, Object> session = new LinkedHashMap<>();
        session.put("nonce", nonce);
        session.put("verifier", verifier);
        session.put("redirectUri", redirectUri);
        redisUtil.set(STATE_PREFIX + state, session, 5, TimeUnit.MINUTES);

        String url = UriComponentsBuilder.fromUriString(metadata.authorizationEndpoint())
                .queryParam("response_type", "code")
                .queryParam("client_id", properties.getClientId())
                .queryParam("redirect_uri", redirectUri)
                .queryParam("scope", properties.getScopes())
                .queryParam("state", state)
                .queryParam("nonce", nonce)
                .queryParam("code_challenge", challenge)
                .queryParam("code_challenge_method", "S256")
                .build()
                .encode()
                .toUriString();
        return new OidcAuthorizeResult(url, state);
    }

    @SuppressWarnings("unchecked")
    public String callback(String code, String state, String error) {
        if (StringUtils.hasText(error)) {
            throw new OidcException(OidcException.Reason.INVALID_STATE, "IdP 返回错误: " + error);
        }
        if (!StringUtils.hasText(code) || !StringUtils.hasText(state)) {
            throw new OidcException(OidcException.Reason.INVALID_STATE, "OIDC 回调缺少 code/state");
        }
        Object stored = consume(STATE_PREFIX + state);
        if (!(stored instanceof Map<?, ?> raw)) {
            throw new OidcException(OidcException.Reason.INVALID_STATE, "OIDC state 无效或已过期");
        }
        Map<String, Object> session = (Map<String, Object>) raw;
        String nonce = String.valueOf(session.get("nonce"));
        String verifier = String.valueOf(session.get("verifier"));
        String redirectUri = String.valueOf(session.get("redirectUri"));

        OidcProviderMetadata metadata = discoveryService.metadata();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        form.put("redirect_uri", redirectUri);
        form.put("client_id", properties.getClientId());
        form.put("client_secret", properties.getClientSecret());
        form.put("code_verifier", verifier);
        var tokenJson = httpClient.postForm(metadata.tokenEndpoint(), form);
        String idToken = tokenJson.path("id_token").asText(null);
        if (!StringUtils.hasText(idToken)) {
            throw new OidcException(OidcException.Reason.INVALID_TOKEN, "Token 响应缺少 id_token");
        }
        JWTClaimsSet claims = tokenVerifier.verify(idToken, nonce);
        SysUser user = mapUser(claims);
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new OidcException(OidcException.Reason.USER_NOT_PROVISIONED, "OIDC 用户已被禁用");
        }

        String loginCode = randomToken(32);
        redisUtil.set(CODE_PREFIX + loginCode, user.getUserId(), 120, TimeUnit.SECONDS);
        return appendQuery(properties.getFrontendCallbackUrl(), "code", loginCode);
    }

    public String errorRedirect(String errorCode) {
        return appendQuery(properties.getFrontendCallbackUrl(), "error", errorCode);
    }

    public com.micro.platform.auth.dto.LoginResponse exchange(String loginCode, String ip, String userAgent) {
        if (!StringUtils.hasText(loginCode)) {
            throw new BusinessException(400, "OIDC 登录码不能为空");
        }
        Object value = consume(CODE_PREFIX + loginCode);
        if (value == null) {
            throw new BusinessException(400, "OIDC 登录码已失效，请重新登录");
        }
        Long userId;
        try {
            userId = Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "OIDC 登录码无效");
        }
        return authService.loginByOidc(userId, ip, userAgent);
    }

    private Object consume(String key) {
        // 兼容 Redis < 6.2（GETDEL 不可用）；state/code 都是一次性短 TTL。
        Object value = redisUtil.get(key);
        redisUtil.delete(key);
        return value;
    }

    private SysUser mapUser(JWTClaimsSet claims) {
        String username = claim(claims, properties.getUsernameClaim());
        if (!StringUtils.hasText(username)) {
            username = claims.getSubject();
        }
        if (!StringUtils.hasText(username)) {
            throw new OidcException(OidcException.Reason.INVALID_TOKEN, "ID Token 缺少用户名");
        }
        username = username.trim();
        if (username.length() > 50) {
            username = username.substring(0, 50);
        }

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .eq(SysUser::getDeleted, 0));
        if (user != null) {
            return user;
        }
        if (!properties.isAutoProvision()) {
            throw new OidcException(OidcException.Reason.USER_NOT_PROVISIONED, "OIDC 用户未开通，请联系管理员");
        }
        String roleCode = properties.getDefaultRoleCode();
        if (!StringUtils.hasText(roleCode)) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC 自动开户未配置默认角色");
        }
        Long roleId = roleMapper.selectRoleIdByCode(roleCode);
        if (roleId == null) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC 自动开户角色不存在: " + roleCode);
        }

        SysUser created = new SysUser();
        created.setUsername(username);
        String displayName = claim(claims, properties.getDisplayNameClaim());
        created.setNickname(StringUtils.hasText(displayName) ? displayName : username);
        String email = claim(claims, properties.getEmailClaim());
        created.setEmail(StringUtils.hasText(email) ? email : null);
        created.setPassword(PASSWORD_ENCODER.encode(UUID.randomUUID().toString()));
        created.setStatus(1);
        created.setCreateTime(LocalDateTime.now());
        created.setUpdateTime(LocalDateTime.now());
        created.setDeleted(0);
        userMapper.insert(created);
        userMapper.batchInsertUserRoleByUserId(created.getUserId(), java.util.List.of(roleId));
        log.info("OIDC 用户自动开户：{}，角色 {}", username, roleCode);
        return created;
    }

    private String claim(JWTClaimsSet claims, String name) {
        if (!StringUtils.hasText(name)) {
            return null;
        }
        try {
            Object value = claims.getClaim(name);
            return value == null ? null : String.valueOf(value);
        } catch (Exception e) {
            return null;
        }
    }

    private String appendQuery(String baseUrl, String key, String value) {
        if (!StringUtils.hasText(baseUrl)) {
            throw new OidcException(OidcException.Reason.CONFIGURATION, "OIDC frontend-callback-url 未配置");
        }
        String encoded = URLEncoder.encode(value, StandardCharsets.UTF_8);
        int hash = baseUrl.indexOf('#');
        if (hash >= 0) {
            String prefix = baseUrl.substring(0, hash);
            String fragment = baseUrl.substring(hash + 1);
            String separator = fragment.contains("?") ? "&" : "?";
            return prefix + "#" + fragment + separator + key + "=" + encoded;
        }
        String separator = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + separator + key + "=" + encoded;
    }

    private String randomToken(int bytes) {
        byte[] value = new byte[bytes];
        RANDOM.nextBytes(value);
        return base64Url(value);
    }

    private String base64Url(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}
