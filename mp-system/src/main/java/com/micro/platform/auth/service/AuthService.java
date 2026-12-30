package com.micro.platform.auth.service;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.http.useragent.UserAgent;
import cn.hutool.http.useragent.UserAgentUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.auth.dto.CaptchaResponse;
import com.micro.platform.auth.dto.LoginRequest;
import com.micro.platform.auth.dto.LoginResponse;
import com.micro.platform.auth.ldap.LdapAuthProperties;
import com.micro.platform.auth.ldap.LdapAuthResult;
import com.micro.platform.auth.ldap.LdapAuthenticationException;
import com.micro.platform.auth.ldap.LdapAuthenticator;
import com.micro.platform.auth.mfa.MfaService;
import com.micro.platform.auth.mfa.MfaTicket;
import com.micro.platform.auth.mfa.MfaTicketService;
import com.micro.platform.auth.password.PasswordExpiryTicket;
import com.micro.platform.auth.password.PasswordExpiryTicketService;
import com.micro.platform.auth.password.PasswordHistoryService;
import com.micro.platform.auth.security.LoginAttemptService;
import com.micro.platform.auth.security.PasswordPolicy;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysRoleMapper;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.EmailNotificationService;
import com.micro.platform.common.core.service.SmsService;
import com.micro.platform.common.redis.util.RedisUtil;
import com.micro.platform.system.entity.SysLoginLog;
import com.micro.platform.system.mapper.SysLoginLogMapper;
import com.wf.captcha.SpecCaptcha;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final String REFRESH_TOKEN_PREFIX = "auth:refresh:";
    private static final String REFRESH_TOKEN_USER_PREFIX = "auth:refresh:user:";
    private static final long REFRESH_TOKEN_DAYS = 7;
    private static final String RESET_CODE_PREFIX = "reset_password:";
    private static final String RESET_CODE_FAIL_PREFIX = "reset_password:fail:";
    private static final String RESET_CODE_COOLDOWN_PREFIX = "reset_password:cooldown:";
    private static final int RESET_CODE_TTL_SECONDS = 600;
    private static final int RESET_CODE_COOLDOWN_SECONDS = 60;
    private static final int RESET_CODE_MAX_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RedisUtil redisUtil;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final LdapAuthenticator ldapAuthenticator;
    private final LdapAuthProperties ldapProperties;
    private final LoginAttemptService loginAttemptService;
    private final PasswordPolicy passwordPolicy;
    private final MfaService mfaService;
    private final MfaTicketService mfaTicketService;
    private final PasswordHistoryService passwordHistoryService;
    private final PasswordExpiryTicketService passwordExpiryTicketService;
    private final BCryptPasswordEncoder passwordEncoder;
    @Autowired(required = false)
    private EmailNotificationService emailNotificationService;
    @Autowired(required = false)
    private SmsService smsService;

    public AuthService(RedisUtil redisUtil, SysUserMapper userMapper, SysRoleMapper roleMapper,
                       SysLoginLogMapper loginLogMapper, LdapAuthenticator ldapAuthenticator,
                       LdapAuthProperties ldapProperties, LoginAttemptService loginAttemptService,
                       PasswordPolicy passwordPolicy, MfaService mfaService,
                       MfaTicketService mfaTicketService,
                       PasswordHistoryService passwordHistoryService,
                       PasswordExpiryTicketService passwordExpiryTicketService) {
        this.redisUtil = redisUtil;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.loginLogMapper = loginLogMapper;
        this.ldapAuthenticator = ldapAuthenticator;
        this.ldapProperties = ldapProperties;
        this.loginAttemptService = loginAttemptService;
        this.passwordPolicy = passwordPolicy;
        this.mfaService = mfaService;
        this.mfaTicketService = mfaTicketService;
        this.passwordHistoryService = passwordHistoryService;
        this.passwordExpiryTicketService = passwordExpiryTicketService;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    /**
     * 生成验证码
     */
    public CaptchaResponse generateCaptcha() {
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
        String code = specCaptcha.text().toLowerCase();
        String captchaKey = UUID.randomUUID().toString();

        // 存储验证码到 Redis，5 分钟过期
        redisUtil.set("captcha:" + captchaKey, code, 300, TimeUnit.SECONDS);

        CaptchaResponse response = new CaptchaResponse();
        response.setCaptchaKey(captchaKey);
        response.setCaptchaImg(specCaptcha.toBase64());
        response.setExpiresIn(300L);

        return response;
    }

    /**
     * 登录
     */
    public LoginResponse login(LoginRequest request) {
        String ip = getIpAddr();
        SysLoginLog loginLog = new SysLoginLog();
        loginLog.setIp(ip);
        loginLog.setUsername(request.getUsername());
        loginLog.setLoginTime(LocalDateTime.now());
        boolean logSaved = false;

        try {
            // 1. 验证验证码
            validateCaptcha(request.getCaptchaKey(), request.getCaptchaCode());

            if (loginAttemptService.isLocked(request.getUsername(), ip)) {
                throw new BusinessException(429, "登录失败次数过多，请 "
                        + loginAttemptService.remainingLockMinutes(request.getUsername(), ip) + " 分钟后重试");
            }

            // 2. 查询本地用户（LDAP 用户可能尚未开户）
            SysUser user = findLocalUser(request.getUsername());
            String authSource = "local";

            // 3. 认证：LDAP 优先，失败时按配置回退本地密码
            if (ldapProperties.isEnabled()) {
                try {
                    LdapAuthResult ldapUser = ldapAuthenticator.authenticate(
                            request.getUsername(), request.getPassword());
                    authSource = "ldap";
                    if (user == null) {
                        if (!ldapProperties.isAutoProvision()) {
                            throw new BusinessException("LDAP 用户未开通，请联系管理员");
                        }
                        user = provisionLdapUser(ldapUser);
                    }
                } catch (LdapAuthenticationException e) {
                    boolean localFallback = ldapProperties.isLocalFallback()
                            && user != null
                            && passwordMatchesLocal(user, request.getPassword());
                    if (!localFallback) {
                        if (e.getReason() == LdapAuthenticationException.Reason.UNAVAILABLE) {
                            throw new BusinessException(503, "认证服务暂时不可用，请联系管理员");
                        }
                        if (e.getReason() == LdapAuthenticationException.Reason.CONFIGURATION) {
                            log.error("LDAP 认证配置错误：{}", e.getMessage());
                            throw new BusinessException(503, "认证服务配置错误，请联系管理员");
                        }
                        throw invalidCredentials(request.getUsername(), ip);
                    }
                    authSource = "local-fallback";
                    log.warn("LDAP 认证失败，用户 {} 使用本地密码兜底：{}",
                            request.getUsername(), e.getReason());
                }
            } else if (user == null || !passwordMatchesLocal(user, request.getPassword())) {
                throw invalidCredentials(request.getUsername(), ip);
            }

            if (user == null) {
                throw invalidCredentials(request.getUsername(), ip);
            }
            if (user.getStatus() == null || user.getStatus() == 0) {
                throw new BusinessException("用户已被禁用，请联系管理员");
            }

            loginAttemptService.clear(request.getUsername(), ip);

            if (mfaService.isEnabled(user.getUserId())) {
                return mfaChallenge(user, authSource, ip, request.getUserAgent(), loginLog);
            }
            return finishLocalLogin(user, authSource, ip, request.getUserAgent());
        } catch (BusinessException e) {
            if (!logSaved) {
                loginLog.setStatus(0);
                loginLog.setMsg(e.getMessage());
                saveLoginLog(loginLog);
            }
            throw e;
        } catch (Exception e) {
            if (!logSaved) {
                loginLog.setStatus(0);
                loginLog.setMsg("登录异常：" + e.getMessage());
                saveLoginLog(loginLog);
            }
            throw new BusinessException("登录失败：" + e.getMessage());
        }
    }

    /**
     * OIDC 已认证用户的会话签发。密码不参与此流程。
     */
    public LoginResponse loginByOidc(Long userId, String ip, String userAgent) {
        SysUser user = requireActiveUser(userId, "OIDC 用户不存在");
        if (mfaService.isEnabled(user.getUserId())) {
            return mfaChallenge(user, "oidc", ip, userAgent, null);
        }
        return issueLogin(user, "oidc", ip, userAgent);
    }

    /**
     * MFA 二次验证：ticket 一次性使用；验证成功后签发正式会话。
     */
    public LoginResponse completeMfaLogin(String ticket, String code, String ip, String userAgent) {
        MfaTicket data = mfaTicketService.resolve(ticket);
        if (data == null) {
            throw new BusinessException(400, "MFA 登录已过期，请重新登录");
        }
        long failures = mfaTicketService.recordFailure(ticket);
        if (failures > 5) {
            mfaTicketService.consume(ticket);
            mfaTicketService.clearFailures(ticket);
            throw new BusinessException(429, "MFA 验证次数过多，请重新登录");
        }
        if (!mfaService.verify(data.userId(), code)) {
            throw new BusinessException(400, "MFA 验证码错误");
        }
        mfaTicketService.consume(ticket);
        mfaTicketService.clearFailures(ticket);
        SysUser user = requireActiveUser(data.userId(), "用户不存在");
        return finishLocalLogin(user, data.authSource(), ip, userAgent);
    }

    /**
     * 密码过期后修改密码并签发会话。
     */
    public LoginResponse completeExpiredPassword(String ticket, String newPassword,
                                                 String ip, String userAgent) {
        PasswordExpiryTicket data = passwordExpiryTicketService.resolve(ticket);
        if (data == null) {
            throw new BusinessException(400, "密码修改链接已过期，请重新登录");
        }
        SysUser user = requireActiveUser(data.userId(), "用户不存在");
        passwordPolicy.validate(newPassword);
        passwordHistoryService.checkNotReused(user.getUserId(), newPassword, user.getPassword());
        String encoded = passwordEncoder.encode(newPassword);
        user.setPassword(encoded);
        user.setPasswordUpdateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        passwordHistoryService.record(user.getUserId(), encoded);
        passwordExpiryTicketService.consume(ticket);
        return issueLogin(user, data.authSource(), ip, userAgent);
    }

    private LoginResponse finishLocalLogin(SysUser user, String authSource, String ip, String userAgent) {
        boolean localPassword = "local".equals(authSource) || "local-fallback".equals(authSource);
        if (localPassword && passwordPolicy.isExpired(user.getPasswordUpdateTime())) {
            String ticket = passwordExpiryTicketService.create(user.getUserId(), authSource);
            SysLoginLog loginLog = new SysLoginLog();
            loginLog.setUserId(user.getUserId());
            loginLog.setUsername(user.getUsername());
            loginLog.setStatus(0);
            loginLog.setIp(ip);
            loginLog.setLoginTime(LocalDateTime.now());
            loginLog.setMsg("密码已过期，等待修改");
            saveLoginLog(loginLog);
            return LoginResponse.builder()
                    .passwordExpired(true)
                    .passwordTicket(ticket)
                    .userId(user.getUserId())
                    .username(user.getUsername())
                    .nickname(user.getNickname())
                    .avatar(user.getAvatar() != null ? user.getAvatar() : "")
                    .authSource(authSource)
                    .build();
        }
        return issueLogin(user, authSource, ip, userAgent);
    }

    private SysUser requireActiveUser(Long userId, String missingMessage) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || (user.getDeleted() != null && user.getDeleted() == 1)) {
            throw new BusinessException(401, missingMessage);
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(403, "用户已被禁用，请联系管理员");
        }
        return user;
    }

    private LoginResponse mfaChallenge(SysUser user, String authSource, String ip,
                                       String userAgent, SysLoginLog existingLog) {
        SysLoginLog loginLog = existingLog == null ? new SysLoginLog() : existingLog;
        loginLog.setUserId(user.getUserId());
        loginLog.setUsername(user.getUsername());
        loginLog.setStatus(0);
        loginLog.setIp(ip);
        loginLog.setLoginTime(LocalDateTime.now());
        loginLog.setMsg("等待 MFA 验证");
        UserAgent agent = (userAgent != null && !userAgent.isEmpty())
                ? UserAgentUtil.parse(userAgent) : UserAgentUtil.parse("Mozilla/5.0");
        loginLog.setBrowser(agent.getBrowser().getName());
        loginLog.setOs(agent.getOs().getName());
        saveLoginLog(loginLog);

        String ticket = mfaTicketService.create(user.getUserId(), authSource);
        return LoginResponse.builder()
                .mfaRequired(true)
                .mfaTicket(ticket)
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar() != null ? user.getAvatar() : "")
                .authSource(authSource)
                .build();
    }

    private LoginResponse issueLogin(SysUser user, String authSource, String ip, String userAgent) {
        SysLoginLog loginLog = new SysLoginLog();
        loginLog.setUserId(user.getUserId());
        loginLog.setUsername(user.getUsername());
        loginLog.setStatus(1);
        loginLog.setIp(ip);
        loginLog.setLoginTime(LocalDateTime.now());
        loginLog.setMsg(switch (authSource) {
            case "ldap" -> "LDAP 登录成功";
            case "local-fallback" -> "本地兜底登录成功";
            case "oidc" -> "OIDC 登录成功";
            default -> "登录成功";
        });
        UserAgent agent = (userAgent != null && !userAgent.isEmpty())
                ? UserAgentUtil.parse(userAgent) : UserAgentUtil.parse("Mozilla/5.0");
        loginLog.setBrowser(agent.getBrowser().getName());
        loginLog.setOs(agent.getOs().getName());
        String location = getRegionByIp(ip);
        loginLog.setLocation(location);
        saveLoginLog(loginLog);
        updateUserLoginInfo(user.getUserId(), ip);

        StpUtil.login(user.getUserId());
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getUserId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setAvatar(user.getAvatar());
        loginUser.setDeptId(user.getDeptId());
        loginUser.setRoleIds(roleMapper.selectActiveRoleIdsByUserId(user.getUserId()));
        loginUser.setRoleCodes(StpUtil.getRoleList());
        loginUser.setPermissions(StpUtil.getPermissionList());
        SaSession session = StpUtil.getSession();
        session.set("loginUser", loginUser);
        session.set("userName", user.getUsername());
        session.set("nickName", user.getNickname());
        session.set("loginIp", ip);
        session.set("loginLocation", location);
        session.set("browser", agent.getBrowser().getName());
        session.set("os", agent.getOs().getName());
        session.set("loginTime", System.currentTimeMillis());
        List<String> roles = loginUser.getRoleCodes();
        if (roles != null && !roles.isEmpty()) {
            session.set("roleKey", String.join(",", roles));
            session.set("roleName", String.join(",", roles));
        }

        String refreshToken = createRefreshToken(user.getUserId());
        log.info("用户登录成功：{}（{}）", user.getUsername(), authSource);
        return LoginResponse.builder()
                .accessToken(StpUtil.getTokenValue())
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400L)
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar() != null ? user.getAvatar() : "")
                .authSource(authSource)
                .build();
    }

    private BusinessException invalidCredentials(String username, String ip) {
        loginAttemptService.recordFailure(username, ip);
        return new BusinessException(400, "用户名或密码错误");
    }

    private SysUser findLocalUser(String username) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, username);
        wrapper.eq(SysUser::getDeleted, 0);
        return userMapper.selectOne(wrapper);
    }

    private boolean passwordMatchesLocal(SysUser user, String rawPassword) {
        return user != null
                && user.getPassword() != null
                && !user.getPassword().isBlank()
                && rawPassword != null
                && passwordEncoder.matches(rawPassword, user.getPassword());
    }

    private SysUser provisionLdapUser(LdapAuthResult ldapUser) {
        List<Long> roleIds = resolveLdapRoleIds(ldapUser.groups());
        if (roleIds.isEmpty()) {
            throw new BusinessException("LDAP 用户未映射到可用角色，请联系管理员");
        }

        SysUser user = new SysUser();
        user.setUsername(ldapUser.username());
        user.setNickname(ldapUser.displayName() == null || ldapUser.displayName().isBlank()
                ? ldapUser.username() : ldapUser.displayName());
        user.setEmail(ldapUser.email());
        // LDAP 用户不保留可用的本地密码；本地兜底只适用于预先设置密码的账号。
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        user.setDeleted(0);
        userMapper.insert(user);
        userMapper.batchInsertUserRoleByUserId(user.getUserId(), roleIds);
        log.info("LDAP 用户自动开户：{}，角色 ID {}", user.getUsername(), roleIds);
        return user;
    }

    private List<Long> resolveLdapRoleIds(List<String> groups) {
        Map<String, String> mapping = parseGroupRoleMap();
        Set<String> roleCodes = new LinkedHashSet<>();
        for (String group : groups) {
            if (group == null) {
                continue;
            }
            String roleCode = mapping.get(group.trim().toLowerCase(Locale.ROOT));
            if (roleCode != null) {
                roleCodes.add(roleCode);
            }
        }
        if (roleCodes.isEmpty() && ldapProperties.getDefaultRoleCode() != null
                && !ldapProperties.getDefaultRoleCode().isBlank()) {
            roleCodes.add(ldapProperties.getDefaultRoleCode().trim());
        }

        List<Long> roleIds = new ArrayList<>();
        for (String roleCode : roleCodes) {
            Long roleId = roleMapper.selectRoleIdByCode(roleCode);
            if (roleId != null) {
                if (!roleIds.contains(roleId)) {
                    roleIds.add(roleId);
                }
            } else {
                log.warn("LDAP 映射的角色不存在，已忽略：{}", roleCode);
            }
        }
        if (roleIds.isEmpty() && ldapProperties.getDefaultRoleCode() != null
                && !ldapProperties.getDefaultRoleCode().isBlank()) {
            Long fallback = roleMapper.selectRoleIdByCode(ldapProperties.getDefaultRoleCode().trim());
            if (fallback != null) {
                roleIds.add(fallback);
            }
        }
        return roleIds;
    }

    private Map<String, String> parseGroupRoleMap() {
        Map<String, String> mapping = new LinkedHashMap<>();
        String raw = ldapProperties.getGroupRoleMap();
        if (raw == null || raw.isBlank()) {
            return mapping;
        }
        for (String item : raw.split("[;\n]")) {
            String entry = item.trim();
            if (entry.isEmpty()) {
                continue;
            }
            int split = entry.lastIndexOf('=');
            if (split <= 0 || split == entry.length() - 1) {
                log.warn("忽略非法 LDAP 组映射配置：{}", entry);
                continue;
            }
            String groupDn = entry.substring(0, split).trim().toLowerCase(Locale.ROOT);
            String roleCode = entry.substring(split + 1).trim();
            if (!groupDn.isEmpty() && !roleCode.isEmpty()) {
                mapping.put(groupDn, roleCode);
            }
        }
        return mapping;
    }

    /**
     * 获取 IP 地址
     */
    private String getIpAddr() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return "127.0.0.1";
            }
            HttpServletRequest request = attributes.getRequest();

            String ip = request.getHeader("x-forwarded-for");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("Proxy-Client-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("WL-Proxy-Client-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("HTTP_CLIENT_IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("HTTP_X_FORWARDED_FOR");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }
            // 多个代理的情况，取第一个 IP
            if (ip != null && ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip;
        } catch (Exception e) {
            log.error("获取 IP 地址失败", e);
            return "127.0.0.1";
        }
    }

    /**
     * 保存登录日志
     */
    private void saveLoginLog(SysLoginLog loginLog) {
        try {
            loginLogMapper.insert(loginLog);
        } catch (Exception e) {
            log.error("保存登录日志失败：{}", e.getMessage());
        }
    }

    /**
     * 更新用户登录信息
     */
    private void updateUserLoginInfo(Long userId, String ip) {
        try {
            SysUser user = new SysUser();
            user.setUserId(userId);
            user.setLoginIp(ip);
            user.setLoginDate(LocalDateTime.now());
            userMapper.updateById(user);
        } catch (Exception e) {
            log.error("更新用户登录信息失败：{}", e.getMessage());
        }
    }

    /**
     * 根据 IP 获取归属地
     */
    private String getRegionByIp(String ip) {
        try {
            String result = cn.hutool.http.HttpUtil.get("https://whois.pconline.com.cn/ipJson.jsp?json=true&ip=" + ip);
            if (result != null && !result.isEmpty()) {
                // 简单解析，返回格式如：{"ip":"...","addr":"..."}
                int idx = result.indexOf("\"addr\":\"");
                if (idx > -1) {
                    String addr = result.substring(idx + 8);
                    addr = addr.substring(0, addr.indexOf("\""));
                    return addr.split(" ")[0]; // 只取省份
                }
            }
        } catch (Exception e) {
            log.warn("获取 IP 归属地失败：{}", e.getMessage());
        }
        return "未知";
    }

    /**
     * 验证验证码
     */
    void validateCaptcha(String captchaKey, String captchaCode) {
        // 验证码必填，不能以空值绕过。
        if (captchaCode == null || captchaCode.isBlank()) {
            throw new BusinessException("验证码不能为空");
        }
        if (captchaKey == null || captchaKey.isBlank()) {
            throw new BusinessException("验证码参数错误");
        }

        String redisKey = "captcha:" + captchaKey;
        Object storedCode = redisUtil.get(redisKey);

        if (storedCode == null) {
            throw new BusinessException("验证码已过期，请重新获取");
        }

        String expected = String.valueOf(storedCode).toLowerCase(Locale.ROOT);
        String provided = captchaCode.toLowerCase(Locale.ROOT);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8))) {
            // 失败即作废，避免同一 captchaKey 被无限尝试猜测。
            redisUtil.delete(redisKey);
            throw new BusinessException("验证码错误，请重新获取");
        }

        // 验证成功后删除验证码，防止重复使用
        redisUtil.delete(redisKey);
    }

    /**
     * 登出
     */
    public void logout() {
        StpUtil.logout();
        log.info("用户登出成功");
    }

    /**
     * 刷新 Token。
     *
     * <p>refresh token 存在 Redis，使用一次后立即删除并轮换；access token 由
     * Sa-Token 重新签发。</p>
     */
    public LoginResponse refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(401, "刷新令牌不能为空");
        }
        Object cached = redisUtil.get(REFRESH_TOKEN_PREFIX + refreshToken);
        if (cached == null) {
            throw new BusinessException(401, "刷新令牌已失效，请重新登录");
        }
        Long userId;
        try {
            userId = Long.valueOf(String.valueOf(cached));
        } catch (NumberFormatException e) {
            throw new BusinessException(401, "刷新令牌无效，请重新登录");
        }
        requireActiveUser(userId, "用户不存在");
        redisUtil.delete(REFRESH_TOKEN_PREFIX + refreshToken);
        redisUtil.sRemove(REFRESH_TOKEN_USER_PREFIX + userId, refreshToken);

        StpUtil.login(userId);
        String newRefreshToken = createRefreshToken(userId);
        return LoginResponse.builder()
                .accessToken(StpUtil.getTokenValue())
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(86400L)
                .userId(userId)
                .build();
    }

    private String createRefreshToken(Long userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redisUtil.set(REFRESH_TOKEN_PREFIX + token, userId, REFRESH_TOKEN_DAYS, TimeUnit.DAYS);
        String userTokensKey = REFRESH_TOKEN_USER_PREFIX + userId;
        redisUtil.sAdd(userTokensKey, token);
        redisUtil.expire(userTokensKey, REFRESH_TOKEN_DAYS, TimeUnit.DAYS);
        return token;
    }

    /**
     * 撤销某用户全部登录态及刷新令牌。供禁用、删除、重置密码等安全事件调用。
     */
    public void revokeUserSessions(Long userId) {
        if (userId == null) {
            return;
        }
        String userTokensKey = REFRESH_TOKEN_USER_PREFIX + userId;
        Set<Object> tokens = redisUtil.sMembers(userTokensKey);
        if (tokens != null && !tokens.isEmpty()) {
            List<String> tokenKeys = new ArrayList<>();
            for (Object token : tokens) {
                if (token != null) {
                    tokenKeys.add(REFRESH_TOKEN_PREFIX + token);
                }
            }
            if (!tokenKeys.isEmpty()) {
                redisUtil.delete(tokenKeys);
            }
        }
        redisUtil.delete(userTokensKey);
        StpUtil.logout(userId);
    }

    /**
     * 发送找回密码验证码
     */
    public void sendResetPasswordCode(String phone) {
        if (phone == null || phone.isEmpty()) {
            throw new BusinessException("手机号不能为空");
        }
        String cooldownKey = RESET_CODE_COOLDOWN_PREFIX + phone;
        if (!Boolean.TRUE.equals(redisUtil.setIfAbsent(cooldownKey, "1",
                RESET_CODE_COOLDOWN_SECONDS, TimeUnit.SECONDS))) {
            throw new BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }

        // 查询用户是否存在
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getPhone, phone);
        SysUser user = userMapper.selectOne(wrapper);

        if (user == null) {
            // 不向调用方暴露手机号是否已注册：响应与发送成功的分支一致。
            log.info("找回密码验证码请求手机号未注册");
            return;
        }

        // 使用密码学安全随机数生成 6 位验证码。
        String code = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
        String redisKey = RESET_CODE_PREFIX + phone;

        // 存储验证码，10 分钟过期
        redisUtil.set(redisKey, code, RESET_CODE_TTL_SECONDS, TimeUnit.SECONDS);
        redisUtil.delete(RESET_CODE_FAIL_PREFIX + phone);

        // 调用短信服务发送验证码
        if (smsService != null) {
            smsService.sendCode(phone, code);
        } else {
            log.info("短信服务未配置，找回密码验证码已生成但未发送");
        }
        
        // 如果手机关联了邮箱，也可以发送邮件通知
        if (user != null && user.getEmail() != null) {
            try {
                emailNotificationService.sendSimpleEmail(
                    user.getEmail(),
                    "密码重置验证码",
                    "您正在申请密码重置，验证码为：" + code + "，10 分钟内有效。如非本人操作，请联系管理员。"
                );
            } catch (Exception e) {
                log.warn("邮件发送失败：{}", e.getMessage());
            }
        }
    }

    /**
     * 重置密码
     */
    public void resetPassword(String phone, String code, String newPassword) {
        if (phone == null || phone.isEmpty()) {
            throw new BusinessException("手机号不能为空");
        }

        // 验证验证码
        String redisKey = RESET_CODE_PREFIX + phone;
        Object storedCode = redisUtil.get(redisKey);

        if (storedCode == null) {
            throw new BusinessException("验证码已过期，请重新获取");
        }

        String providedCode = code == null ? "" : code.trim();
        boolean codeMatches = MessageDigest.isEqual(
                String.valueOf(storedCode).getBytes(StandardCharsets.UTF_8),
                providedCode.getBytes(StandardCharsets.UTF_8));
        if (!codeMatches) {
            String failKey = RESET_CODE_FAIL_PREFIX + phone;
            Long attempts = redisUtil.increment(failKey);
            if (attempts != null && attempts == 1L) {
                redisUtil.expire(failKey, RESET_CODE_TTL_SECONDS, TimeUnit.SECONDS);
            }
            if (attempts != null && attempts >= RESET_CODE_MAX_ATTEMPTS) {
                redisUtil.delete(redisKey);
                redisUtil.delete(failKey);
                throw new BusinessException(429, "验证码错误次数过多，请重新获取");
            }
            throw new BusinessException("验证码错误");
        }

        // 查询用户
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getPhone, phone);
        SysUser user = userMapper.selectOne(wrapper);

        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 更新密码
        passwordPolicy.validate(newPassword);
        passwordHistoryService.checkNotReused(user.getUserId(), newPassword, user.getPassword());
        String encoded = passwordEncoder.encode(newPassword);
        user.setPassword(encoded);
        user.setPasswordUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        passwordHistoryService.record(user.getUserId(), encoded);
        revokeUserSessions(user.getUserId());

        // 删除验证码
        redisUtil.delete(redisKey);
        redisUtil.delete(RESET_CODE_FAIL_PREFIX + phone);

        log.info("用户 {} 重置密码成功", phone);
    }
}
