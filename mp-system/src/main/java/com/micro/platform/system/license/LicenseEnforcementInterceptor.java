package com.micro.platform.system.license;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.micro.platform.common.core.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 在强制授权模式下，每次请求都按当前时间检查 License。
 *
 * <p>登录和 License 管理接口在访问配置中单独放行，方便管理员在到期后续期并重新加载。</p>
 */
public class LicenseEnforcementInterceptor implements HandlerInterceptor {

    public static final int LICENSE_INVALID_CODE = 40301;

    private final LicenseService licenseService;
    private final ObjectMapper objectMapper;

    public LicenseEnforcementInterceptor(LicenseService licenseService, ObjectMapper objectMapper) {
        this.licenseService = licenseService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !licenseService.isEnforced()) {
            return true;
        }
        LicenseStatus status = licenseService.status();
        if (status.valid()) {
            return true;
        }

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        String detail = status.message() == null ? "License 无效" : status.message();
        objectMapper.writeValue(response.getWriter(),
                Result.error(LICENSE_INVALID_CODE, "License 已失效，业务功能不可用：" + detail));
        return false;
    }
}
