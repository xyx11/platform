package com.micro.platform.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.system.license.LicenseService;
import com.micro.platform.system.license.LicenseStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/license")
@Tag(name = "License 授权")
public class LicenseController {

    private final LicenseService licenseService;

    public LicenseController(LicenseService licenseService) {
        this.licenseService = licenseService;
    }

    @GetMapping("/status")
    @Operation(summary = "License 状态")
    @SaCheckPermission("system:license:query")
    public Result<LicenseStatus> status() {
        return Result.success(licenseService.status());
    }

    @PostMapping("/reload")
    @Operation(summary = "重新加载 License")
    @SaCheckPermission("system:license:reload")
    @OperationLog(module = "License", type = OperationType.UPDATE, description = "重新加载 License")
    public Result<LicenseStatus> reload() {
        return Result.success(licenseService.reload());
    }
}
