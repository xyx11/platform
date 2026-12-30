package com.micro.platform.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.micro.platform.common.core.result.Result;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SysCommonControllerTest {

    private final SysCommonController controller = new SysCommonController();

    @Test
    void uploadRequiresFileUploadPermissionAndUsesRandomSafeName() throws Exception {
        byte[] content = "upload-test".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "report.PDF", "application/pdf", content);
        Path saved = null;
        try {
            Result<Map<String, String>> result = controller.upload(file);

            assertEquals(200, result.getCode());
            String filename = result.getData().get("fileName");
            assertTrue(filename.matches("[0-9a-f]{32}\\.pdf"));
            saved = Path.of(System.getProperty("java.io.tmpdir")).resolve(filename);
            assertTrue(Files.isRegularFile(saved));
            assertArrayEquals(content, Files.readAllBytes(saved));
        } finally {
            if (saved != null) {
                Files.deleteIfExists(saved);
            }
        }

        Method upload = SysCommonController.class.getMethod("upload", MultipartFile.class);
        assertArrayEquals(new String[]{"system:file:upload"},
                upload.getAnnotation(SaCheckPermission.class).value());
    }

    @Test
    void uploadDropsUnsafeExtensionFromClientFilename() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../report<bad>", "application/octet-stream", "x".getBytes(StandardCharsets.UTF_8));
        Path saved = null;
        try {
            String filename = controller.upload(file).getData().get("fileName");
            assertTrue(filename.matches("[0-9a-f]{32}"));
            saved = Path.of(System.getProperty("java.io.tmpdir")).resolve(filename);
            assertTrue(Files.isRegularFile(saved));
        } finally {
            if (saved != null) {
                Files.deleteIfExists(saved);
            }
        }
    }

    @Test
    void downloadRejectsTraversalAndRequiresFileQueryPermission() throws Exception {
        assertEquals(HttpStatus.BAD_REQUEST, controller.download("../secret.txt").getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.download("sub\\secret.txt").getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.download("not-exists-" + UUID.randomUUID()).getStatusCode());

        Method download = SysCommonController.class.getMethod("download", String.class);
        assertArrayEquals(new String[]{"system:file:query"},
                download.getAnnotation(SaCheckPermission.class).value());
    }

    @Test
    void downloadReadsAFileInsideTempDirectory() throws Exception {
        String filename = "dsh-test-" + UUID.randomUUID() + ".txt";
        Path file = Path.of(System.getProperty("java.io.tmpdir")).resolve(filename);
        byte[] content = "download-test".getBytes(StandardCharsets.UTF_8);
        Files.write(file, content);
        try {
            ResponseEntity<byte[]> response = controller.download(filename);

            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertNotNull(response.getBody());
            assertArrayEquals(content, response.getBody());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void uploadImportExportAndTemplatesUseFilePermissions() throws Exception {
        Method importData = SysCommonController.class.getMethod(
                "importData", MultipartFile.class, String.class);
        Method exportData = SysCommonController.class.getMethod("exportData", List.class, String.class);
        Method template = SysCommonController.class.getMethod("getTemplate", String.class);

        assertArrayEquals(new String[]{"system:file:upload"},
                importData.getAnnotation(SaCheckPermission.class).value());
        assertArrayEquals(new String[]{"system:file:query"},
                exportData.getAnnotation(SaCheckPermission.class).value());
        assertArrayEquals(new String[]{"system:file:query"},
                template.getAnnotation(SaCheckPermission.class).value());
    }

    @Test
    void excelTemplateExportAndImportWorkWithCompatiblePoi() throws Exception {
        ResponseEntity<byte[]> template = controller.getTemplate("user");
        assertEquals(HttpStatus.OK, template.getStatusCode());
        byte[] templateBytes = template.getBody();
        assertNotNull(templateBytes);
        assertTrue(templateBytes.length > 2);
        assertEquals(0x50, templateBytes[0] & 0xff);
        assertEquals(0x4b, templateBytes[1] & 0xff);

        ResponseEntity<byte[]> exported = controller.exportData(
                List.of(Map.of("name", "unit-test")), "unit-test");
        assertEquals(HttpStatus.OK, exported.getStatusCode());
        assertNotNull(exported.getBody());
        assertTrue(exported.getBody().length > 2);

        MockMultipartFile file = new MockMultipartFile(
                "file", "template.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                templateBytes);
        Result<Map<String, Object>> imported = controller.importData(file, "user");
        assertEquals(200, imported.getCode());
        assertNotNull(imported.getData().get("data"));
        assertTrue(((Number) imported.getData().get("count")).intValue() >= 1);
    }
}
