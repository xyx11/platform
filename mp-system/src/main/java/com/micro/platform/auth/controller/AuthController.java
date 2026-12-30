package com.micro.platform.auth.controller;

import com.micro.platform.auth.dto.CaptchaResponse;
import com.micro.platform.auth.dto.LoginRequest;
import com.micro.platform.auth.dto.LoginResponse;
import com.micro.platform.auth.service.AuthService;
import cn.dev33.satoken.stp.StpUtil;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.core.util.SecurityUtil;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器
 */
@Tag(name = "认证管理", description = "用户登录、登出、验证码等")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "获取验证码")
    @GetMapping("/captcha")
    public Result<CaptchaResponse> captcha() {
        return Result.success(authService.generateCaptcha());
    }

    @Operation(summary = "用户登录")
    @OperationLog(module = "认证管理", type = OperationType.LOGIN, description = "用户登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            // 增加额外校验
            if (request == null) {
                return Result.error("登录信息不能为空");
            }
            if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
                return Result.error("用户名不能为空");
            }
            if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
                return Result.error("密码不能为空");
            }
            return Result.success(authService.login(request));
        } catch (BusinessException e) {
            return Result.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("登录异常", e);
            return Result.error("登录失败，请稍后重试");
        }
    }

    @Operation(summary = "当前登录用户信息")
    @GetMapping("/me")
    public Result<Map<String, Object>> me() {
        if (!StpUtil.isLogin()) {
            return Result.unauthorized("登录状态失效，请重新登录");
        }
        LoginUser loginUser = SecurityUtil.getLoginUser();
        Map<String, Object> info = new HashMap<>();
        info.put("userId", StpUtil.getLoginId());
        info.put("username", loginUser == null ? null : loginUser.getUsername());
        info.put("nickname", loginUser == null ? null : loginUser.getNickname());
        info.put("avatar", loginUser == null ? null : loginUser.getAvatar());
        info.put("roles", StpUtil.getRoleList());
        info.put("permissions", StpUtil.getPermissionList());
        return Result.success(info);
    }

    @Operation(summary = "密码过期后修改密码")
    @OperationLog(module = "认证管理", type = OperationType.UPDATE, description = "密码过期修改", recordParams = false)
    @PostMapping("/password/expire")
    public Result<LoginResponse> expirePassword(@RequestBody Map<String, String> body,
                                                HttpServletRequest request) {
        try {
            return Result.success(authService.completeExpiredPassword(
                    body.get("ticket"), body.get("newPassword"),
                    clientIp(request), request.getHeader("User-Agent")));
        } catch (BusinessException e) {
            return Result.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("密码过期修改失败", e);
            return Result.error("密码修改失败，请稍后重试");
        }
    }

    @Operation(summary = "用户登出")
    @OperationLog(module = "认证管理", type = OperationType.LOGOUT, description = "用户登出")
    @PostMapping("/logout")
    public Result<Void> logout() {
        try {
            authService.logout();
            return Result.success();
        } catch (Exception e) {
            return Result.error("登出失败: " + e.getMessage());
        }
    }

    @Operation(summary = "刷新 Token")
    @PostMapping("/refresh")
    public Result<com.micro.platform.auth.dto.LoginResponse> refresh(@RequestBody Map<String, String> params) {
        try {
            return Result.success(authService.refreshToken(params.get("refreshToken")));
        } catch (Exception e) {
            return Result.error(401, "刷新Token失败: " + e.getMessage());
        }
    }

    @Operation(summary = "发送找回密码验证码")
    @OperationLog(module = "认证管理", type = OperationType.OTHER, description = "发送找回密码验证码")
    @PostMapping("/reset-password/code")
    public Result<Void> sendResetPasswordCode(@RequestBody Map<String, String> params) {
        try {
            String phone = params.get("phone");
            authService.sendResetPasswordCode(phone);
            return Result.success();
        } catch (BusinessException e) {
            return Result.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("发送重置密码验证码失败", e);
            return Result.error("发送验证码失败，请稍后重试");
        }
    }

    @Operation(summary = "重置密码")
    @OperationLog(module = "认证管理", type = OperationType.UPDATE, description = "重置密码", recordParams = false)
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@RequestBody Map<String, String> params) {
        try {
            String phone = params.get("phone");
            String code = params.get("code");
            String newPassword = params.get("newPassword");
            authService.resetPassword(phone, code, newPassword);
            return Result.success();
        } catch (BusinessException e) {
            return Result.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("重置密码失败", e);
            return Result.error("重置密码失败，请稍后重试");
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

}
