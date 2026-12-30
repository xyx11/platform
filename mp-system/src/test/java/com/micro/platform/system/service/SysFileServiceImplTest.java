package com.micro.platform.system.service;

import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.entity.SysFile;
import com.micro.platform.system.mapper.SysFileMapper;
import com.micro.platform.system.service.impl.SysFileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SysFileServiceImplTest {

    @TempDir
    Path uploadDir;

    private SysFileServiceImpl service;
    private SysFileMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = mock(SysFileMapper.class);
        when(mapper.insert(any(SysFile.class))).thenReturn(1);
        service = new SysFileServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "uploadPath", uploadDir.toString());
    }

    @Test
    void uploadSanitizesTraversalInOriginalFilenameAndExtension() throws Exception {
        byte[] content = "safe-content".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf/../../escape", "text/plain", content);

        SysFile saved = service.uploadFile(file);

        assertTrue(saved.getFileName().matches("\\d{8}/[0-9a-f]{32}"),
                "path-like original filename must not contribute path segments or an extension");
        assertTrue(saved.getOriginalName().equals("escape"));
        Path stored = uploadDir.resolve(saved.getFileName()).normalize();
        assertTrue(stored.startsWith(uploadDir.toAbsolutePath().normalize()));
        assertTrue(Files.isRegularFile(stored));
        assertArrayEquals(content, Files.readAllBytes(stored));
    }

    @Test
    void uploadKeepsOnlyWhitelistedExtension() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.PDF", "application/pdf", "ok".getBytes(StandardCharsets.UTF_8));

        SysFile saved = service.uploadFile(file);

        assertTrue(saved.getFileName().matches("\\d{8}/[0-9a-f]{32}\\.pdf"));
        assertTrue(uploadDir.resolve(saved.getFileName()).normalize()
                .startsWith(uploadDir.toAbsolutePath().normalize()));
    }

    @Test
    void readFileReturnsStoredContent() throws Exception {
        byte[] content = "stored-file".getBytes(StandardCharsets.UTF_8);
        SysFile saved = service.uploadFile(new MockMultipartFile(
                "file", "download.txt", "text/plain", content));
        saved.setFileId(77L);
        when(mapper.selectById(77L)).thenReturn(saved);

        assertArrayEquals(content, service.readFile(77L));
    }

    @Test
    void readFileRejectsRecordWithEscapingUpdatePath() {
        SysFile bad = new SysFile();
        bad.setFileId(88L);
        bad.setFileName("../outside");
        when(mapper.selectById(88L)).thenReturn(bad);

        BusinessException error = assertThrows(BusinessException.class, () -> service.readFile(88L));

        assertEquals(400, error.getCode());
    }
}
