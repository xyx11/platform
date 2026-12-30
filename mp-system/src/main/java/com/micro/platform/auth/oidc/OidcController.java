package com.micro.platform.auth.oidc;

import com.micro.platform.auth.dto.LoginResponse;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

/**
 * 通用 OIDC 登录入口。前端拿授权 URL 跳 IdP，回调后换一次性登录码。
 */
@RestController
@RequestMapping("/auth/oidc")
public class OidcController {

    private static final Logger log = LoggerFactory.getLogger(OidcController.class);

    private final OidcAuthService oidcAuthService;

    public OidcController(OidcAuthService oidcAuthService) {
        this.oidcAuthService = oidcAuthService;
    }

    @GetMapping("/config")
    public Result<Map<String, Object>> config() {
        return Result.success(oidcAuthService.config());
    }

    @GetMapping("/authorize")
    public Result<Map<String, Object>> authorize() {
        try {
            OidcAuthorizeResult result = oidcAuthService.authorize();
            return Result.success(Map.of(
                    "authorizationUrl", result.authorizationUrl(),
                    "state", result.state()));
        } catch (OidcException e) {
            throw new BusinessException(mapCode(e), e.getMessage());
        }
    }

    @GetMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) {
        try {
            String redirect = oidcAuthService.callback(code, state, error);
            return redirect(redirect);
        } catch (OidcException e) {
            log.warn("OIDC 回调失败：{} - {}", e.getReason(), e.getMessage());
            return redirect(oidcAuthService.errorRedirect("oidc_failed"));
        }
    }

    @PostMapping("/exchange")
    public Result<LoginResponse> exchange(@RequestBody Map<String, String> body,
                                          HttpServletRequest request) {
        try {
            LoginResponse login = oidcAuthService.exchange(body.get("code"),
                    clientIp(request), request.getHeader("User-Agent"));
            return Result.success(login);
        } catch (OidcException e) {
            throw new BusinessException(mapCode(e), e.getMessage());
        }
    }

    private int mapCode(OidcException e) {
        return switch (e.getReason()) {
            case INVALID_STATE, INVALID_TOKEN, USER_NOT_PROVISIONED -> 400;
            case UNAVAILABLE, CONFIGURATION -> 503;
        };
    }

    private ResponseEntity<Void> redirect(String url) {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
