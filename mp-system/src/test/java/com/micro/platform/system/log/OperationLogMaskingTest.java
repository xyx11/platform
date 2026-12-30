package com.micro.platform.system.log;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.micro.platform.common.log.aspect.OperationLogAspect;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperationLogMaskingTest {

    @Test
    void masksVerificationCodesButKeepsBusinessCodes() {
        ObjectNode root = new ObjectMapper().createObjectNode();
        root.put("code", "123456");
        root.put("captchaCode", "abcdef");
        root.put("smsCode", "654321");
        root.put("newPassword", "Secret123!");
        root.put("formCode", "leave_form");
        root.putArray("nested").addObject().put("recoveryCode", "AAAA-BBBB");

        OperationLogAspect aspect = new OperationLogAspect();
        ReflectionTestUtils.invokeMethod(aspect, "maskSensitive", root);

        assertEquals("***", root.path("code").asText());
        assertEquals("***", root.path("captchaCode").asText());
        assertEquals("***", root.path("smsCode").asText());
        assertEquals("***", root.path("newPassword").asText());
        assertEquals("leave_form", root.path("formCode").asText());
        assertEquals("***", root.path("nested").get(0).path("recoveryCode").asText());
    }
}
