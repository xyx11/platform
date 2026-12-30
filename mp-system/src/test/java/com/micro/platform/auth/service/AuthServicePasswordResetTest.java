package com.micro.platform.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import com.micro.platform.auth.ldap.LdapAuthProperties;
import com.micro.platform.auth.ldap.LdapAuthenticator;
import com.micro.platform.auth.mfa.MfaService;
import com.micro.platform.auth.mfa.MfaTicketService;
import com.micro.platform.auth.password.PasswordExpiryTicketService;
import com.micro.platform.auth.password.PasswordHistoryService;
import com.micro.platform.auth.security.LoginAttemptService;
import com.micro.platform.auth.security.PasswordPolicy;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.redis.util.RedisUtil;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysLoginLogMapper;
import com.micro.platform.system.mapper.SysRoleMapper;
import com.micro.platform.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServicePasswordResetTest {

    private static final String PHONE = "13800000000";
    private static final String CODE_KEY = "reset_password:" + PHONE;
    private static final String FAIL_KEY = "reset_password:fail:" + PHONE;
    private static final String COOLDOWN_KEY = "reset_password:cooldown:" + PHONE;

    @Mock
    private RedisUtil redisUtil;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysRoleMapper roleMapper;
    @Mock
    private SysLoginLogMapper loginLogMapper;
    @Mock
    private LdapAuthenticator ldapAuthenticator;
    @Mock
    private LdapAuthProperties ldapProperties;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private PasswordPolicy passwordPolicy;
    @Mock
    private MfaService mfaService;
    @Mock
    private MfaTicketService mfaTicketService;
    @Mock
    private PasswordHistoryService passwordHistoryService;
    @Mock
    private PasswordExpiryTicketService passwordExpiryTicketService;

    @InjectMocks
    private AuthService authService;

    @Test
    void fifthWrongCodeInvalidatesResetCode() {
        when(redisUtil.get(CODE_KEY)).thenReturn("123456");
        when(redisUtil.increment(FAIL_KEY)).thenReturn(5L);

        BusinessException error = assertThrows(BusinessException.class,
                () -> authService.resetPassword(PHONE, "000000", "StrongPass123!"));

        assertEquals(429, error.getCode());
        verify(redisUtil).delete(CODE_KEY);
        verify(redisUtil).delete(FAIL_KEY);
        verify(passwordPolicy, never()).validate(anyString());
    }

    @Test
    void firstWrongCodeStartsAttemptWindow() {
        when(redisUtil.get(CODE_KEY)).thenReturn("123456");
        when(redisUtil.increment(FAIL_KEY)).thenReturn(1L);

        BusinessException error = assertThrows(BusinessException.class,
                () -> authService.resetPassword(PHONE, "000000", "StrongPass123!"));

        assertEquals("验证码错误", error.getMessage());
        verify(redisUtil).expire(eq(FAIL_KEY), eq(600L), eq(TimeUnit.SECONDS));
    }

    @Test
    void sendResetCodeUsesSixDigitSecureRandomCodeAndHasCooldown() {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setPhone(PHONE);
        when(redisUtil.setIfAbsent(COOLDOWN_KEY, "1", 60L, TimeUnit.SECONDS)).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(user);

        authService.sendResetPasswordCode(PHONE);

        ArgumentCaptor<Object> codeCaptor = ArgumentCaptor.forClass(Object.class);
        verify(redisUtil).set(eq(CODE_KEY), codeCaptor.capture(), eq(600L), eq(TimeUnit.SECONDS));
        assertTrue(String.valueOf(codeCaptor.getValue()).matches("\\d{6}"));
        verify(redisUtil).delete(FAIL_KEY);
    }

    @Test
    void resetCodeCooldownRejectsRapidResend() {
        when(redisUtil.setIfAbsent(COOLDOWN_KEY, "1", 60L, TimeUnit.SECONDS)).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class,
                () -> authService.sendResetPasswordCode(PHONE));

        assertEquals(429, error.getCode());
        verify(userMapper, never()).selectOne(any());
    }

    @Test
    void sendResetCodeDoesNotRevealWhetherPhoneIsRegistered() {
        when(redisUtil.setIfAbsent(COOLDOWN_KEY, "1", 60L, TimeUnit.SECONDS)).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(null);

        authService.sendResetPasswordCode(PHONE);

        verify(redisUtil, never()).set(eq(CODE_KEY), any(), any(Long.class), eq(TimeUnit.SECONDS));
    }

    @Test
    void failedCaptchaIsInvalidatedAfterFirstWrongAttempt() {
        when(redisUtil.get("captcha:test-key")).thenReturn("abcd");

        BusinessException error = assertThrows(BusinessException.class,
                () -> authService.validateCaptcha("test-key", "wrong"));

        assertEquals("验证码错误，请重新获取", error.getMessage());
        verify(redisUtil).delete("captcha:test-key");
    }

    @Test
    void successfulResetInvalidatesExistingSessions() {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setPhone(PHONE);
        user.setPassword("old-hash");
        when(redisUtil.get(CODE_KEY)).thenReturn("123456");
        when(userMapper.selectOne(any())).thenReturn(user);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            authService.resetPassword(PHONE, "123456", "StrongPass123!");
            stp.verify(() -> StpUtil.logout(1L));
        }

        verify(userMapper).updateById(user);
        verify(passwordHistoryService).record(eq(1L), anyString());
        verify(redisUtil).delete("auth:refresh:user:1");
        verify(redisUtil).delete(CODE_KEY);
    }
}
