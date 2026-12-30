package com.micro.platform.system.utils;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UploadFileUtilsTest {

    @Test
    void cleansPathAndControlCharactersFromOriginalFilename() {
        assertEquals("escape", UploadFileUtils.cleanFileName("report.pdf/../../escape", "fallback"));
        assertEquals("a__b", UploadFileUtils.cleanFileName("a\r\nb", "fallback"));
        assertEquals("fallback", UploadFileUtils.cleanFileName("", "fallback"));
    }

    @Test
    void acceptsOnlySimpleExtensions() {
        assertEquals(".pdf", UploadFileUtils.safeExtension("report.PDF"));
        assertEquals("", UploadFileUtils.safeExtension("report.pdf/../../escape"));
        assertEquals("", UploadFileUtils.safeExtension("report"));
        assertEquals("", UploadFileUtils.safeExtension("report.toolongextension"));
    }

    @Test
    void resolvesOnlyPathsInsideRoot() {
        Path root = Path.of("/tmp/root");

        assertEquals(root.resolve("20261226/file.pdf"), UploadFileUtils.resolveWithin(root, "20261226/file.pdf"));
        assertThrows(IllegalArgumentException.class, () -> UploadFileUtils.resolveWithin(root, "../escape"));
        assertThrows(IllegalArgumentException.class, () -> UploadFileUtils.resolveWithin(root, "/etc/passwd"));
    }
}
