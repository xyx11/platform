package com.micro.platform.auth.mfa;

import cn.dev33.satoken.stp.StpUtil;
import com.micro.platform.auth.dto.LoginResponse;
import com.micro.platform.auth.service.AuthService;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.core.util.SecurityUtil;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * MFA 绑定/验证接口。
 */
@RestController
@RequestMapping("/auth/mfa")
@Tag(name = "MFA")
public class MfaController {

    private final MfaService mfaService;
    private final AuthService authService;
    private final SysUserMapper userMapper;

    public MfaController(MfaService mfaService, AuthService authService, SysUserMapper userMapper) {
        this.mfaService = mfaService;
        this.authService = authService;
        this.userMapper = userMapper;
    }

    @GetMapping("/status")
    @Operation(summary = "MFA 状态")
    public Result<MfaStatus> status() {
        StpUtil.checkLogin();
        return Result.success(mfaService.status(SecurityUtil.getUserId()));
    }

    @PostMapping("/setup")
    @Operation(summary = "生成 MFA secret")
    public Result<MfaSetup> setup() {
        StpUtil.checkLogin();
        Long userId = SecurityUtil.getUserId();
        SysUser user = userMapper.selectById(userId);
        return Result.success(mfaService.setup(userId, user == null ? null : user.getUsername()));
    }

    @PostMapping("/enable")
    @Operation(summary = "确认 MFA 验证码并启用")
    public Result<MfaEnableResult> enable(@RequestBody Map<String, String> body) {
        StpUtil.checkLogin();
        List<String> codes = mfaService.enable(SecurityUtil.getUserId(), body.get("code"));
        return Result.success(new MfaEnableResult(codes));
    }

    @PostMapping("/recovery-codes")
    @Operation(summary = "重新生成 MFA 恢复码")
    public Result<MfaEnableResult> recoveryCodes(@RequestBody Map<String, String> body) {
        StpUtil.checkLogin();
        List<String> codes = mfaService.regenerateRecoveryCodes(
                SecurityUtil.getUserId(), body.get("code"));
        return Result.success(new MfaEnableResult(codes));
    }

    @PostMapping("/disable")
    @Operation(summary = "关闭 MFA")
    public Result<Void> disable(@RequestBody Map<String, String> body) {
        StpUtil.checkLogin();
        mfaService.disable(SecurityUtil.getUserId(), body.get("code"));
        return Result.success();
    }

    @PostMapping("/verify")
    @Operation(summary = "MFA 二次验证并签发会话")
    public Result<LoginResponse> verify(@RequestBody Map<String, String> body,
                                        HttpServletRequest request) {
        LoginResponse login = authService.completeMfaLogin(body.get("ticket"), body.get("code"),
                clientIp(request), request.getHeader("User-Agent"));
        return Result.success(login);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
