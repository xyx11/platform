package com.micro.platform.system.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.impl.ServiceImplX;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.entity.SysFile;
import com.micro.platform.system.mapper.SysFileMapper;
import com.micro.platform.system.service.SysFileService;
import com.micro.platform.system.utils.UploadFileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class SysFileServiceImpl extends ServiceImplX<SysFileMapper, SysFile> implements SysFileService {

    private static final Logger log = LoggerFactory.getLogger(SysFileServiceImpl.class);

    @Value("${file.upload.path:./uploads}")
    private String uploadPath;

    @Override
    public Page<SysFile> selectFilePage(Integer pageNum, Integer pageSize) {
        Page<SysFile> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysFile> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(SysFile::getCreateTime);
        return baseMapper.selectPage(page, wrapper);
    }

    @Override
    public SysFile uploadFile(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        // 生成文件名
        String originalFilename = UploadFileUtils.cleanFileName(file.getOriginalFilename(), "unnamed");
        String extension = UploadFileUtils.safeExtension(originalFilename);
        String fileName = DateUtil.format(new Date(), "yyyyMMdd")
                + "/" + IdUtil.fastSimpleUUID() + extension;

        // 只允许写入上传根目录内，文件名和扩展名均由服务端清洗。
        Path destFile = resolveUploadPath(fileName);
        Files.createDirectories(destFile.getParent());
        file.transferTo(destFile.toFile());

        // 保存数据库
        SysFile sysFile = new SysFile();
        sysFile.setFileName(fileName);
        sysFile.setOriginalName(originalFilename);
        sysFile.setFileExt(extension.replace(".", ""));
        sysFile.setFileSize(file.getSize());
        sysFile.setFileType(file.getContentType());
        sysFile.setFileUrl("/uploads/" + fileName);
        sysFile.setCreateBy(SecurityUtil.getUserId());

        save(sysFile);
        return sysFile;
    }

    @Override
    public byte[] readFile(Long fileId) throws IOException {
        SysFile sysFile = getById(fileId);
        if (sysFile == null) {
            throw new BusinessException(404, "文件不存在");
        }
        Path file = resolveUploadPath(sysFile.getFileName());
        if (!Files.isRegularFile(file)) {
            throw new BusinessException(404, "文件不存在或已被删除");
        }
        return Files.readAllBytes(file);
    }

    @Override
    public void removeFile(Long fileId) {
        SysFile sysFile = getById(fileId);
        if (sysFile != null) {
            // 历史非法路径不删除物理文件，避免逃逸上传目录。
            try {
                Path tempFile = resolveUploadPath(sysFile.getFileName());
                if (Files.isRegularFile(tempFile)) {
                    Files.deleteIfExists(tempFile);
                }
            } catch (IOException | RuntimeException e) {
                log.warn("跳过非法文件路径的物理删除：{}", sysFile.getFileName());
            }
            // 删除数据库记录
            removeById(fileId);
        }
    }

    @Override
    public void batchRemove(List<Long> fileIds) {
        for (Long fileId : fileIds) {
            removeFile(fileId);
        }
    }

    @Override
    public Page<SysFile> selectFilePage(SysFile file, Integer pageNum, Integer pageSize) {
        Page<SysFile> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysFile> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(file.getOriginalName()), SysFile::getOriginalName, file.getOriginalName())
                .like(StringUtils.hasText(file.getFileExt()), SysFile::getFileExt, file.getFileExt())
                .eq(file.getFileType() != null && !file.getFileType().isEmpty(), SysFile::getFileType, file.getFileType())
                .orderByDesc(SysFile::getCreateTime);
        return baseMapper.selectPage(page, wrapper);
    }

    @Override
    public Map<String, Object> getFileStats() {
        Map<String, Object> stats = new HashMap<>();

        // 统计文件总数
        long totalFileCount = baseMapper.selectCount(null);
        stats.put("totalFileCount", totalFileCount);

        // 统计总文件大小（字节）
        List<SysFile> allFiles = list();
        long totalSize = allFiles.stream().mapToLong(SysFile::getFileSize).sum();
        stats.put("totalSize", totalSize);
        stats.put("totalSizeFormatted", formatFileSize(totalSize));

        // 统计不同扩展名的文件数量
        Map<String, Long> extCount = allFiles.stream()
                .collect(Collectors.groupingBy(SysFile::getFileExt, Collectors.counting()));
        stats.put("extCount", extCount);

        // 最近上传的文件数（最近 7 天）
        long recentFileCount = allFiles.stream()
                .filter(f -> f.getCreateTime() != null &&
                        System.currentTimeMillis() - f.getCreateTime().atZone(java.time.ZoneId.systemDefault())
                                .toInstant().toEpochMilli() < TimeUnit.DAYS.toMillis(7))
                .count();
        stats.put("recentFileCount", recentFileCount);

        return stats;
    }

    @Override
    public byte[] exportFile(SysFile file) {
        try {
            LambdaQueryWrapper<SysFile> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(StringUtils.hasText(file.getOriginalName()), SysFile::getOriginalName, file.getOriginalName())
                    .like(StringUtils.hasText(file.getFileExt()), SysFile::getFileExt, file.getFileExt())
                    .eq(file.getFileType() != null && !file.getFileType().isEmpty(), SysFile::getFileType, file.getFileType())
                    .orderByDesc(SysFile::getCreateTime);
            List<SysFile> list = baseMapper.selectList(wrapper);

            ByteArrayOutputStream os = new ByteArrayOutputStream();
            EasyExcel.write(os, SysFile.class)
                    .sheet("文件管理")
                    .doWrite(list);
            return os.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("导出文件数据失败：" + e.getMessage());
        }
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(long size) {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024.0));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0));
        }
    }

    private Path resolveUploadPath(String relativeName) {
        try {
            return UploadFileUtils.resolveWithin(Path.of(uploadPath), relativeName);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
    }
}
