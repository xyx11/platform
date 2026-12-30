package com.micro.platform.system.controller;

import cn.hutool.core.util.StrUtil;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.common.redis.util.RedisUtil;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.service.SysUserService;
import com.micro.platform.common.core.service.EmailNotificationService;
import com.micro.platform.common.core.service.SmsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 个人中心控制器
 */
@Tag(name = "个人中心", description = "个人信息管理")
@RestController
@RequestMapping("/system/user")
public class SysProfileController {

    private static final Logger log = LoggerFactory.getLogger(SysProfileController.class);
    private static final SecureRandom CODE_RANDOM = new SecureRandom();
    private static final int CODE_MAX_ATTEMPTS = 5;

    private final SysUserService sysUserService;
    private final RedisUtil redisUtil;
    private final EmailNotificationService emailNotificationService;
    private final SmsService smsService;

    public SysProfileController(SysUserService sysUserService, RedisUtil redisUtil,
                                EmailNotificationService emailNotificationService,
                                SmsService smsService) {
        this.sysUserService = sysUserService;
        this.redisUtil = redisUtil;
        this.emailNotificationService = emailNotificationService;
        this.smsService = smsService;
    }

    @Operation(summary = "获取个人信息")
    @GetMapping("/profile")
    public Result<SysUser> getProfile() {
        Long userId = SecurityUtil.getUserId();
        SysUser user = sysUserService.getById(userId);
        if (user != null) {
            user.setPassword(null);
        }
        return Result.success(user);
    }

    @Operation(summary = "获取用户详情（包含部门信息）")
    @GetMapping("/detail")
    public Result<Map<String, Object>> getUserDetail() {
        Long userId = SecurityUtil.getUserId();
        return Result.success(sysUserService.getUserDetail(userId));
    }

    @Operation(summary = "修改个人信息")
    @OperationLog(module = "个人中心", type = OperationType.UPDATE, description = "修改个人信息")
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody SysUser user) {
        Long userId = SecurityUtil.getUserId();
        if (user == null) {
            throw new BusinessException(400, "请求参数不能为空");
        }
        Integer gender = user.getGender();
        if (gender != null && gender != 0 && gender != 1) {
            throw new BusinessException(400, "性别参数不合法");
        }
        String nickname = user.getNickname();
        if (nickname != null) {
            nickname = nickname.trim();
            if (nickname.isEmpty()) {
                throw new BusinessException(400, "昵称不能为空");
            }
            if (nickname.length() > 50) {
                throw new BusinessException(400, "昵称不能超过50个字符");
            }
        }

        // 只复制个人资料允许编辑的字段，绝不能把请求体整体传给 updateById：
        // phone/email 必须走验证码接口，username/password/status/deptId/deleted 等只能由
        // 管理员在授予对应权限后修改。
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setNickname(nickname);
        update.setGender(gender);
        if (nickname != null || gender != null) {
            sysUserService.updateById(update);
        }
        return Result.success();
    }

    @Operation(summary = "修改密码")
    @OperationLog(module = "个人中心", type = OperationType.UPDATE, description = "修改密码")
    @PutMapping("/profile/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> params) {
        Long userId = SecurityUtil.getUserId();
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        sysUserService.changePassword(userId, oldPassword, newPassword);
        return Result.success();
    }

    @Operation(summary = "上传头像")
    @OperationLog(module = "个人中心", type = OperationType.UPDATE, description = "上传头像")
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        try {
            Long userId = SecurityUtil.getUserId();
            String avatarUrl = sysUserService.uploadAvatar(file, userId);
            return Result.success(avatarUrl);
        } catch (Exception e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    @Operation(summary = "修改手机号")
    @OperationLog(module = "个人中心", type = OperationType.UPDATE, description = "修改手机号")
    @PutMapping("/profile/phone")
    public Result<Void> updatePhone(@RequestBody Map<String, String> params) {
        Long userId = SecurityUtil.getUserId();
        String phone = params.get("phone");
        String code = params.get("code");

        if (StrUtil.isBlank(phone)) {
            return Result.error("手机号不能为空");
        }

        if (StrUtil.isBlank(code)) {
            return Result.error("验证码不能为空");
        }
        // 验证短信验证码
        if (!verifyCode("sms:change_phone:" + phone, "sms:fail:change_phone:" + phone, code)) {
            return Result.error("验证码错误或已过期");
        }

        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setPhone(phone);
        sysUserService.updateById(user);
        return Result.success();
    }

    @Operation(summary = "修改邮箱")
    @OperationLog(module = "个人中心", type = OperationType.UPDATE, description = "修改邮箱")
    @PutMapping("/profile/email")
    public Result<Void> updateEmail(@RequestBody Map<String, String> params) {
        Long userId = SecurityUtil.getUserId();
        String email = params.get("email");
        String code = params.get("code");

        if (StrUtil.isBlank(email)) {
            return Result.error("邮箱不能为空");
        }

        // 验证邮箱格式
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return Result.error("邮箱格式不正确");
        }

        if (StrUtil.isBlank(code)) {
            return Result.error("验证码不能为空");
        }
        // 验证邮箱验证码
        if (!verifyCode("email:change_email:" + email, "email:fail:change_email:" + email, code)) {
            return Result.error("验证码错误或已过期");
        }

        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setEmail(email);
        sysUserService.updateById(user);
        return Result.success();
    }

    @Operation(summary = "发送手机验证码")
    @OperationLog(module = "个人中心", type = OperationType.OTHER, description = "发送手机验证码")
    @PostMapping("/sms/code")
    public Result<Void> sendSmsCode(@RequestBody Map<String, String> params) {
        String phone = params.get("phone");
        String type = params.get("type");
        if (type == null || type.isEmpty()) {
            type = "change_phone";
        }

        if (StrUtil.isBlank(phone)) {
            return Result.error("手机号不能为空");
        }
        if (!Boolean.TRUE.equals(redisUtil.setIfAbsent("sms:cooldown:" + phone,
                "1", 60, TimeUnit.SECONDS))) {
            return Result.error(429, "验证码发送过于频繁，请稍后再试");
        }

        // 生成 6 位验证码
        String code = String.format(Locale.ROOT, "%06d", CODE_RANDOM.nextInt(1_000_000));

        // 存储验证码到 Redis，5 分钟过期
        String cacheKey = "sms:" + type + ":" + phone;
        redisUtil.set(cacheKey, code, 300, TimeUnit.SECONDS);
        redisUtil.delete("sms:fail:" + type + ":" + phone);

        // 调用短信服务发送验证码
        if (smsService != null) {
            smsService.sendCode(phone, code);
        } else {
            log.info("短信服务未配置，验证码已生成但未发送");
        }

        return Result.success();
    }

    @Operation(summary = "发送邮箱验证码")
    @OperationLog(module = "个人中心", type = OperationType.OTHER, description = "发送邮箱验证码")
    @PostMapping("/email/code")
    public Result<Void> sendEmailCode(@RequestBody Map<String, String> params) {
        String email = params.get("email");
        String type = params.get("type");
        if (type == null || type.isEmpty()) {
            type = "change_email";
        }

        if (StrUtil.isBlank(email)) {
            return Result.error("邮箱不能为空");
        }

        // 验证邮箱格式
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return Result.error("邮箱格式不正确");
        }
        if (!Boolean.TRUE.equals(redisUtil.setIfAbsent("email:cooldown:" + email,
                "1", 60, TimeUnit.SECONDS))) {
            return Result.error(429, "验证码发送过于频繁，请稍后再试");
        }

        // 生成 6 位验证码
        String code = String.format(Locale.ROOT, "%06d", CODE_RANDOM.nextInt(1_000_000));

        // 存储验证码到 Redis，5 分钟过期
        String cacheKey = "email:" + type + ":" + email;
        redisUtil.set(cacheKey, code, 300, TimeUnit.SECONDS);
        redisUtil.delete("email:fail:" + type + ":" + email);

        // 调用邮件服务发送验证码
        try {
            emailNotificationService.sendSimpleEmail(email, "邮箱验证码", "您的验证码是：" + code + "，5 分钟内有效");
        } catch (Exception e) {
            log.warn("邮件发送失败，验证码已存储到 Redis，请稍后重试");
        }

        return Result.success();
    }

    private boolean verifyCode(String cacheKey, String failKey, String code) {
        String cachedCode = (String) redisUtil.get(cacheKey);
        if (cachedCode == null) {
            return false;
        }
        boolean matches = MessageDigest.isEqual(
                cachedCode.getBytes(StandardCharsets.UTF_8),
                code.trim().getBytes(StandardCharsets.UTF_8));
        if (matches) {
            redisUtil.delete(cacheKey);
            redisUtil.delete(failKey);
            return true;
        }
        Long attempts = redisUtil.increment(failKey);
        if (attempts != null && attempts == 1L) {
            redisUtil.expire(failKey, 300, TimeUnit.SECONDS);
        }
        if (attempts != null && attempts >= CODE_MAX_ATTEMPTS) {
            redisUtil.delete(cacheKey);
            redisUtil.delete(failKey);
        }
        return false;
    }
}
