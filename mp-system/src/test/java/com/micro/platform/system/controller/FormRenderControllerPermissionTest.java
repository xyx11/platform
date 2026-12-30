package com.micro.platform.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class FormRenderControllerPermissionTest {

    @Test
    void everyFormRenderEndpointRequiresWorkflowQueryPermission() {
        SaCheckPermission permission = FormRenderController.class.getAnnotation(SaCheckPermission.class);

        assertArrayEquals(new String[]{"system:workflow:query"}, permission.value());
    }
}
