package com.micro.platform.system.utils;

import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 上传文件名与保存路径的安全处理。
 */
public final class UploadFileUtils {

    private static final Pattern SAFE_EXTENSION = Pattern.compile("\\.[a-z0-9]{1,10}");

    private UploadFileUtils() {
    }

    /**
     * 只保留 basename，并移除控制字符。
     */
    public static String cleanFileName(String filename, String fallback) {
        String base = StringUtils.getFilename(filename);
        if (!StringUtils.hasText(base)) {
            base = fallback;
        }
        return base.replaceAll("[\\p{Cntrl}]", "_");
    }

    /**
     * 返回小写且只含字母数字的扩展名（包含前导点），否则返回空串。
     */
    public static String safeExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        String extension = filename.substring(dot).toLowerCase(Locale.ROOT);
        return SAFE_EXTENSION.matcher(extension).matches() ? extension : "";
    }

    /**
     * 解析目标路径，并强制其位于给定根目录下。
     */
    public static Path resolveWithin(Path root, String relativeName) {
        if (!StringUtils.hasText(relativeName)) {
            throw new IllegalArgumentException("文件路径不能为空");
        }
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path target = normalizedRoot.resolve(relativeName).normalize();
        if (!target.startsWith(normalizedRoot) || target.equals(normalizedRoot)) {
            throw new IllegalArgumentException("非法文件路径");
        }
        return target;
    }
}
